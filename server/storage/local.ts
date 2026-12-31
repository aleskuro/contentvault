import { randomUUID } from 'node:crypto';
import { mkdirSync } from 'node:fs';
import { mkdir, rename, rm } from 'node:fs/promises';
import { dirname, join, relative, resolve, sep } from 'node:path';

/** Where uploaded bytes live. Swap this for object storage without touching services. */
export interface FileStorage {
  /** Uploads are written here first, then moved by `store`. */
  readonly tempDir: string;
  /** Moves a finished upload into storage and returns its key. */
  store(tempPath: string, workspaceId: string, extension: string): Promise<string>;
  /** Absolute path of a stored file. */
  pathOf(key: string): string;
  remove(key: string): Promise<void>;
}

export class LocalFileStorage implements FileStorage {
  private readonly root: string;
  readonly tempDir: string;

  constructor(dataDir: string) {
    this.root = resolve(dataDir, 'files');
    this.tempDir = resolve(dataDir, 'uploads-in-progress');
    mkdirSync(this.root, { recursive: true });
    mkdirSync(this.tempDir, { recursive: true });
  }

  async store(tempPath: string, workspaceId: string, extension: string): Promise<string> {
    const id = randomUUID();
    const key = [workspaceId, id.slice(0, 2), `${id}${extension}`].join('/');
    const target = this.pathOf(key);
    await mkdir(dirname(target), { recursive: true });
    await rename(tempPath, target);
    return key;
  }

  pathOf(key: string): string {
    const path = join(this.root, ...key.split('/'));
    const inside = relative(this.root, path);
    if (inside === '' || inside.startsWith('..') || inside.startsWith(sep)) throw new Error('File key is outside storage');
    return path;
  }

  async remove(key: string): Promise<void> {
    await rm(this.pathOf(key), { force: true });
  }
}
