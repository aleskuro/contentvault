import { randomUUID } from 'node:crypto';
import { text } from 'drizzle-orm/sqlite-core';

export const now = () => new Date().toISOString();

export const primaryId = () =>
  text('id')
    .primaryKey()
    .$defaultFn(() => randomUUID());

/** ISO 8601 UTC timestamps. They sort correctly as text. */
export const createdAt = () => text('created_at').notNull().$defaultFn(now);
export const updatedAt = () => text('updated_at').notNull().$defaultFn(now);

export const jsonList = (name: string) =>
  text(name, { mode: 'json' })
    .$type<string[]>()
    .notNull()
    .$defaultFn(() => []);
