import { existsSync } from 'node:fs';
import { join, resolve } from 'node:path';
import dotenv from 'dotenv';

export interface Config {
  port: number;
  host: string;
  dataDir: string;
  maxUploadBytes: number;
  sessionDays: number;
  cookieSecure: boolean;
  allowRegistration: boolean;
  /** Failed sign-ins allowed per address and account in 15 minutes. */
  signInAttempts: number;
  /** scrypt N parameter. Lowered in tests to keep them fast. */
  passwordCost: number;
  /** Built client to serve, or null when Vite serves it. */
  clientDir: string | null;
}

function integer(name: string, fallback: number, min = 0): number {
  const raw = process.env[name];
  if (raw === undefined || raw === '') return fallback;
  const value = Number(raw);
  if (!Number.isInteger(value) || value < min) {
    throw new Error(`${name} must be a whole number of at least ${min}, but it is "${raw}"`);
  }
  return value;
}

function flag(name: string, fallback: boolean): boolean {
  const raw = process.env[name]?.toLowerCase();
  if (raw === undefined || raw === '') return fallback;
  if (raw === 'true' || raw === '1') return true;
  if (raw === 'false' || raw === '0') return false;
  throw new Error(`${name} must be true or false, but it is "${raw}"`);
}

export function loadConfig(): Config {
  dotenv.config({ quiet: true });
  const clientDir = resolve('dist/client');
  return {
    port: integer('PORT', 4000, 1),
    host: process.env.HOST || '127.0.0.1',
    dataDir: resolve(process.env.DATA_DIR || './data'),
    maxUploadBytes: integer('MAX_UPLOAD_MB', 200, 1) * 1024 * 1024,
    sessionDays: integer('SESSION_DAYS', 30, 1),
    cookieSecure: flag('COOKIE_SECURE', false),
    allowRegistration: flag('ALLOW_REGISTRATION', true),
    signInAttempts: integer('SIGN_IN_ATTEMPTS', 10, 1),
    passwordCost: 2 ** 15,
    clientDir: existsSync(join(clientDir, 'index.html')) ? clientDir : null,
  };
}
