import type { Request } from 'express';
import type { z } from 'zod';
import type { User } from '@shared/types';
import type { WorkspaceContext } from '../context';
import { notFound, unauthorized } from './errors';

declare global {
  // eslint-disable-next-line @typescript-eslint/no-namespace
  namespace Express {
    interface Request {
      user?: User;
      ctx?: WorkspaceContext;
    }
  }
}

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function parse<T extends z.ZodTypeAny>(schema: T, value: unknown): z.output<T> {
  return schema.parse(value ?? {});
}

/** Reads an ID from the path. A malformed ID cannot exist, so it is a 404. */
export function pathId(req: Request, name = 'id', what = 'Record'): string {
  const value = req.params[name];
  if (typeof value !== 'string' || !UUID.test(value)) throw notFound(what);
  return value;
}

export function currentUser(req: Request): User {
  if (!req.user) throw unauthorized();
  return req.user;
}

export function context(req: Request): WorkspaceContext {
  if (!req.ctx) throw new Error('This route is missing the workspace middleware');
  return req.ctx;
}
