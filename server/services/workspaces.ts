import { and, asc, eq, sql } from 'drizzle-orm';
import type { WorkspaceRole } from '@shared/constants';
import type { Member, WorkspaceMembership } from '@shared/types';
import type { WorkspaceContext } from '../context';
import type { Db } from '../db/client';
import { now } from '../db/schema/columns';
import { users, workspaceMembers, workspaces } from '../db/schema';
import { badRequest, conflict, notFound } from '../lib/errors';

export function findMembership(db: Db, workspaceId: string, userId: string) {
  return db
    .select({ role: workspaceMembers.role })
    .from(workspaceMembers)
    .where(and(eq(workspaceMembers.workspaceId, workspaceId), eq(workspaceMembers.userId, userId)))
    .get();
}

export function listWorkspaces(db: Db, userId: string): WorkspaceMembership[] {
  return db
    .select({ id: workspaces.id, name: workspaces.name, role: workspaceMembers.role })
    .from(workspaceMembers)
    .innerJoin(workspaces, eq(workspaces.id, workspaceMembers.workspaceId))
    .where(eq(workspaceMembers.userId, userId))
    .orderBy(asc(workspaceMembers.createdAt), asc(workspaces.name))
    .all();
}

export function createWorkspace(db: Db, userId: string, name: string): WorkspaceMembership {
  return db.transaction(() => {
    const workspace = db.insert(workspaces).values({ name }).returning().get();
    db.insert(workspaceMembers).values({ workspaceId: workspace.id, userId, role: 'owner' }).run();
    return { id: workspace.id, name: workspace.name, role: 'owner' };
  });
}

export function renameWorkspace(ctx: WorkspaceContext, name: string): WorkspaceMembership {
  ctx.db.update(workspaces).set({ name, updatedAt: now() }).where(eq(workspaces.id, ctx.workspaceId)).run();
  return { id: ctx.workspaceId, name, role: ctx.role };
}

export function listMembers(ctx: WorkspaceContext): Member[] {
  return ctx.db
    .select({
      userId: users.id,
      name: users.name,
      email: users.email,
      role: workspaceMembers.role,
      joinedAt: workspaceMembers.createdAt,
    })
    .from(workspaceMembers)
    .innerJoin(users, eq(users.id, workspaceMembers.userId))
    .where(eq(workspaceMembers.workspaceId, ctx.workspaceId))
    .orderBy(asc(workspaceMembers.createdAt), asc(users.name))
    .all();
}

function ownerCount(ctx: WorkspaceContext): number {
  const row = ctx.db
    .select({ count: sql<number>`count(*)` })
    .from(workspaceMembers)
    .where(and(eq(workspaceMembers.workspaceId, ctx.workspaceId), eq(workspaceMembers.role, 'owner')))
    .get();
  return row?.count ?? 0;
}

function requireMember(ctx: WorkspaceContext, userId: string) {
  const member = findMembership(ctx.db, ctx.workspaceId, userId);
  if (!member) throw notFound('Member');
  return member;
}

export function addMember(ctx: WorkspaceContext, email: string, role: WorkspaceRole): Member[] {
  const user = ctx.db.select().from(users).where(eq(users.email, email)).get();
  if (!user) {
    const message = 'No account uses that email. Ask them to create an account first.';
    throw badRequest(message, { email: message });
  }
  if (findMembership(ctx.db, ctx.workspaceId, user.id)) {
    throw conflict('That person is already a member', { email: 'That person is already a member' });
  }
  ctx.db.insert(workspaceMembers).values({ workspaceId: ctx.workspaceId, userId: user.id, role }).run();
  return listMembers(ctx);
}

export function changeMemberRole(ctx: WorkspaceContext, userId: string, role: WorkspaceRole): Member[] {
  return ctx.db.transaction(() => {
    const member = requireMember(ctx, userId);
    if (member.role === 'owner' && role !== 'owner' && ownerCount(ctx) === 1) {
      throw conflict('A workspace needs at least one owner. Make someone else an owner first.');
    }
    ctx.db
      .update(workspaceMembers)
      .set({ role })
      .where(and(eq(workspaceMembers.workspaceId, ctx.workspaceId), eq(workspaceMembers.userId, userId)))
      .run();
    return listMembers(ctx);
  });
}

export function removeMember(ctx: WorkspaceContext, userId: string): void {
  ctx.db.transaction(() => {
    const member = requireMember(ctx, userId);
    if (member.role === 'owner' && ownerCount(ctx) === 1) {
      throw conflict('A workspace needs at least one owner. Make someone else an owner first.');
    }
    ctx.db
      .delete(workspaceMembers)
      .where(and(eq(workspaceMembers.workspaceId, ctx.workspaceId), eq(workspaceMembers.userId, userId)))
      .run();
  });
}
