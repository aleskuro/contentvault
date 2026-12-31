import type { RequestHandler } from 'express';
import type { WorkspaceRole } from '@shared/constants';
import type { Db } from '../db/client';
import { forbidden, notFound } from '../lib/errors';
import { context, currentUser, pathId } from '../lib/http';
import { findMembership } from '../services/workspaces';
import type { FileStorage } from '../storage/local';

const RANK: Record<WorkspaceRole, number> = { viewer: 0, editor: 1, owner: 2 };
const SAFE_METHODS = new Set(['GET', 'HEAD', 'OPTIONS']);

/**
 * Blocks cross-site writes. Browsers send Origin on every write, so a page on
 * another site cannot use a signed-in person's cookie. Tools without an
 * Origin header are not browsers and are not affected by this attack.
 */
export const sameOriginWrites: RequestHandler = (req, _res, next) => {
  const origin = req.headers.origin;
  if (SAFE_METHODS.has(req.method) || !origin) return next();
  let host: string | null = null;
  try {
    host = new URL(origin).host;
  } catch {
    // "null" and other opaque origins never match.
  }
  next(host !== null && host === req.headers.host ? undefined : forbidden('Requests from other sites are not allowed'));
};

/**
 * Confirms membership and attaches the workspace context. People outside the
 * workspace get a 404, so its existence is not revealed.
 */
export function workspaceAccess(db: Db, storage: FileStorage): RequestHandler {
  return (req, _res, next) => {
    const user = currentUser(req);
    const workspaceId = pathId(req, 'workspaceId', 'Workspace');
    const membership = findMembership(db, workspaceId, user.id);
    if (!membership) throw notFound('Workspace');
    req.ctx = { db, storage, workspaceId, userId: user.id, role: membership.role };
    next();
  };
}

export function requireRole(role: WorkspaceRole): RequestHandler {
  return (req, _res, next) => {
    if (RANK[context(req).role] < RANK[role]) {
      throw forbidden(role === 'owner' ? 'Only workspace owners can do that' : 'You have view-only access to this workspace');
    }
    next();
  };
}

/** Lets everyone read and only editors and owners write. */
export const editorsWrite: RequestHandler = (req, res, next) =>
  SAFE_METHODS.has(req.method) ? next() : requireRole('editor')(req, res, next);
