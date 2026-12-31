import { createHash, randomBytes } from 'node:crypto';
import { and, eq, gt, lte, ne } from 'drizzle-orm';
import type { Session, User } from '@shared/types';
import type { Config } from '../config';
import type { Db } from '../db/client';
import { now } from '../db/schema/columns';
import { sessions, users } from '../db/schema';
import { AppError, badRequest, conflict, forbidden } from '../lib/errors';
import { AttemptLimiter } from '../lib/attempts';
import { hashPassword, verifyPassword } from '../lib/passwords';
import { createWorkspace, listWorkspaces } from './workspaces';

const DAY_MS = 86_400_000;

const hashToken = (token: string) => createHash('sha256').update(token).digest('hex');
const publicUser = ({ id, name, email }: User): User => ({ id, name, email });

export interface SignedIn {
  token: string;
  session: Session;
}

export class AuthService {
  private readonly limiter: AttemptLimiter;
  /** Compared against when the email is unknown, so both cases take equally long. */
  private readonly decoyHash: Promise<string>;

  constructor(
    private readonly db: Db,
    private readonly config: Pick<Config, 'sessionDays' | 'allowRegistration' | 'signInAttempts' | 'passwordCost'>,
  ) {
    this.limiter = new AttemptLimiter(config.signInAttempts);
    this.decoyHash = hashPassword(randomBytes(16).toString('hex'), config.passwordCost);
    db.delete(sessions).where(lte(sessions.expiresAt, now())).run();
  }

  private expiry(): string {
    return new Date(Date.now() + this.config.sessionDays * DAY_MS).toISOString();
  }

  private startSession(user: User): SignedIn {
    const token = randomBytes(32).toString('base64url');
    this.db.insert(sessions).values({ id: hashToken(token), userId: user.id, expiresAt: this.expiry() }).run();
    return { token, session: this.describe(user) };
  }

  describe(user: User): Session {
    return { user: publicUser(user), workspaces: listWorkspaces(this.db, user.id) };
  }

  async register(input: { name: string; email: string; password: string; workspaceName?: string }): Promise<SignedIn> {
    if (!this.config.allowRegistration) throw forbidden('New accounts are turned off on this server');
    const passwordHash = await hashPassword(input.password, this.config.passwordCost);
    return this.db.transaction(() => {
      const taken = this.db.select({ id: users.id }).from(users).where(eq(users.email, input.email)).get();
      if (taken) {
        const message = 'An account with that email already exists';
        throw conflict(message, { email: message });
      }
      const user = this.db.insert(users).values({ name: input.name, email: input.email, passwordHash }).returning().get();
      createWorkspace(this.db, user.id, input.workspaceName || `${input.name}'s workspace`);
      return this.startSession(user);
    });
  }

  async signIn(email: string, password: string, address: string): Promise<SignedIn> {
    const key = `${address}|${email}`;
    if (this.limiter.isBlocked(key)) {
      throw new AppError(429, 'too_many_attempts', 'Too many failed attempts. Wait 15 minutes and try again.');
    }
    const user = this.db.select().from(users).where(eq(users.email, email)).get();
    const matches = await verifyPassword(password, user?.passwordHash ?? (await this.decoyHash));
    if (!user || !matches) {
      this.limiter.fail(key);
      throw new AppError(401, 'invalid_credentials', 'That email and password do not match');
    }
    this.limiter.clear(key);
    return this.startSession(user);
  }

  /** Finds the signed-in user, extending the session once it is half used. */
  resume(token: string): User | null {
    const id = hashToken(token);
    const row = this.db
      .select({ id: users.id, name: users.name, email: users.email, expiresAt: sessions.expiresAt })
      .from(sessions)
      .innerJoin(users, eq(users.id, sessions.userId))
      .where(and(eq(sessions.id, id), gt(sessions.expiresAt, now())))
      .get();
    if (!row) return null;
    if (Date.parse(row.expiresAt) - Date.now() < (this.config.sessionDays * DAY_MS) / 2) {
      this.db.update(sessions).set({ expiresAt: this.expiry() }).where(eq(sessions.id, id)).run();
    }
    return publicUser(row);
  }

  signOut(token: string): void {
    this.db.delete(sessions).where(eq(sessions.id, hashToken(token))).run();
  }

  rename(userId: string, name: string): Session {
    const user = this.db.update(users).set({ name, updatedAt: now() }).where(eq(users.id, userId)).returning().get();
    if (!user) throw badRequest('That account no longer exists');
    return this.describe(user);
  }

  /** Changes the password and signs out every other device. */
  async changePassword(userId: string, current: string, next: string, token: string): Promise<void> {
    const user = this.db.select().from(users).where(eq(users.id, userId)).get();
    if (!user || !(await verifyPassword(current, user.passwordHash))) {
      const message = 'That is not your current password';
      throw badRequest(message, { currentPassword: message });
    }
    const passwordHash = await hashPassword(next, this.config.passwordCost);
    this.db.transaction(() => {
      this.db.update(users).set({ passwordHash, updatedAt: now() }).where(eq(users.id, userId)).run();
      this.db.delete(sessions).where(and(eq(sessions.userId, userId), ne(sessions.id, hashToken(token)))).run();
    });
  }
}
