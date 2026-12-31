import { sql } from 'drizzle-orm';
import {
  type AnySQLiteColumn,
  check,
  integer,
  sqliteTable,
  text,
  uniqueIndex,
} from 'drizzle-orm/sqlite-core';
import type { CampaignStatus, LabelColor, LabelIcon } from '../../../shared/constants';
import { workspaces } from './accounts';
import { createdAt, primaryId, updatedAt } from './columns';

const workspaceId = () =>
  text('workspace_id')
    .notNull()
    .references(() => workspaces.id, { onDelete: 'cascade' });

export const categories = sqliteTable(
  'categories',
  {
    id: primaryId(),
    workspaceId: workspaceId(),
    name: text('name').notNull(),
    description: text('description'),
    color: text('color').$type<LabelColor>().notNull(),
    icon: text('icon').$type<LabelIcon>().notNull(),
    position: integer('position').notNull().default(0),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [uniqueIndex('categories_name_unique').on(t.workspaceId, sql`lower(${t.name})`)],
);

export const tags = sqliteTable(
  'tags',
  {
    id: primaryId(),
    workspaceId: workspaceId(),
    name: text('name').notNull(),
    color: text('color').$type<LabelColor>().notNull(),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [uniqueIndex('tags_name_unique').on(t.workspaceId, sql`lower(${t.name})`)],
);

export const contentPillars = sqliteTable(
  'content_pillars',
  {
    id: primaryId(),
    workspaceId: workspaceId(),
    name: text('name').notNull(),
    description: text('description'),
    color: text('color').$type<LabelColor>().notNull(),
    position: integer('position').notNull().default(0),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [uniqueIndex('content_pillars_name_unique').on(t.workspaceId, sql`lower(${t.name})`)],
);

/** Topics and subtopics. A row with a parent is a subtopic. */
export const topics = sqliteTable(
  'topics',
  {
    id: primaryId(),
    workspaceId: workspaceId(),
    parentId: text('parent_id').references((): AnySQLiteColumn => topics.id, { onDelete: 'cascade' }),
    name: text('name').notNull(),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [
    uniqueIndex('topics_name_unique')
      .on(t.workspaceId, sql`lower(${t.name})`)
      .where(sql`${t.parentId} is null`),
    uniqueIndex('subtopics_name_unique')
      .on(t.parentId, sql`lower(${t.name})`)
      .where(sql`${t.parentId} is not null`),
  ],
);

export const collections = sqliteTable(
  'collections',
  {
    id: primaryId(),
    workspaceId: workspaceId(),
    name: text('name').notNull(),
    description: text('description'),
    color: text('color').$type<LabelColor>().notNull(),
    icon: text('icon').$type<LabelIcon>().notNull(),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [uniqueIndex('collections_name_unique').on(t.workspaceId, sql`lower(${t.name})`)],
);

export const campaigns = sqliteTable(
  'campaigns',
  {
    id: primaryId(),
    workspaceId: workspaceId(),
    name: text('name').notNull(),
    description: text('description'),
    goal: text('goal'),
    status: text('status').$type<CampaignStatus>().notNull(),
    startDate: text('start_date'),
    endDate: text('end_date'),
    color: text('color').$type<LabelColor>().notNull(),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [
    uniqueIndex('campaigns_name_unique').on(t.workspaceId, sql`lower(${t.name})`),
    check('campaigns_status_check', sql`${t.status} in ('planned', 'active', 'completed')`),
  ],
);
