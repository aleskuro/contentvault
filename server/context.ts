import type { WorkspaceRole } from '@shared/constants';
import type { Db } from './db/client';
import type { FileStorage } from './storage/local';

/**
 * Who is asking and in which workspace. Every workspace service takes this as
 * its first argument and must filter by `workspaceId`.
 */
export interface WorkspaceContext {
  db: Db;
  storage: FileStorage;
  workspaceId: string;
  userId: string;
  role: WorkspaceRole;
}
