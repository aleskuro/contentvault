import { sql } from 'drizzle-orm';
import { check, index, integer, sqliteTable, text, uniqueIndex } from 'drizzle-orm/sqlite-core';
import type { CalendarEntryType, IdeaStatus, LabelColor, Platform, SearchEntityType } from '../../../shared/constants';
import type { SavedViewScope } from '../../../shared/schemas/planning';
import type { ActivityChange } from '../../../shared/types';
import { users, workspaces } from './accounts';
import { createdAt, primaryId, updatedAt } from './columns';
import { ideas } from './ideas';

const workspaceId = () =>
  text('workspace_id')
    .notNull()
    .references(() => workspaces.id, { onDelete: 'cascade' });

/**
 * Dated items other than an idea's own publication date: cross-posts,
 * milestones, tasks and events. They can stand alone or belong to an idea.
 */
export const calendarEntries = sqliteTable(
  'calendar_entries',
  {
    id: primaryId(),
    workspaceId: workspaceId(),
    ideaId: text('idea_id').references(() => ideas.id, { onDelete: 'cascade' }),
    title: text('title').notNull(),
    type: text('type').$type<CalendarEntryType>().notNull(),
    date: text('date').notNull(),
    time: text('time'),
    platform: text('platform').$type<Platform>(),
    notes: text('notes'),
    completed: integer('completed', { mode: 'boolean' }).notNull().default(false),
    createdBy: text('created_by').references(() => users.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [
    index('calendar_entries_date_idx').on(t.workspaceId, t.date),
    index('calendar_entries_idea_idx').on(t.ideaId),
    check('calendar_entries_type_check', sql`${t.type} in ('crosspost', 'milestone', 'task', 'event')`),
  ],
);

export const activityLogs = sqliteTable(
  'activity_logs',
  {
    id: primaryId(),
    workspaceId: workspaceId(),
    actorId: text('actor_id').references(() => users.id, { onDelete: 'set null' }),
    entityType: text('entity_type').notNull(),
    /** Not a foreign key: history outlives the record it describes. */
    entityId: text('entity_id').notNull(),
    entityLabel: text('entity_label').notNull(),
    action: text('action').notNull(),
    changes: text('changes', { mode: 'json' }).$type<ActivityChange[]>().notNull(),
    createdAt: createdAt(),
  },
  (t) => [
    index('activity_logs_entity_idx').on(t.workspaceId, t.entityType, t.entityId, t.createdAt),
    index('activity_logs_recent_idx').on(t.workspaceId, t.createdAt),
  ],
);

/** A named filter, sort and layout for a list page. Private to its owner. */
export const savedViews = sqliteTable(
  'saved_views',
  {
    id: primaryId(),
    workspaceId: workspaceId(),
    userId: text('user_id')
      .notNull()
      .references(() => users.id, { onDelete: 'cascade' }),
    scope: text('scope').$type<SavedViewScope>().notNull(),
    name: text('name').notNull(),
    query: text('query').notNull(),
    createdAt: createdAt(),
  },
  (t) => [uniqueIndex('saved_views_name_unique').on(t.workspaceId, t.userId, t.scope, sql`lower(${t.name})`)],
);

/**
 * One row per searchable record. The FTS5 table `search_fts` indexes these
 * columns and is kept in step by triggers (see the search migration).
 */
export const searchDocuments = sqliteTable(
  'search_documents',
  {
    id: integer('id').primaryKey({ autoIncrement: true }),
    workspaceId: workspaceId(),
    entityType: text('entity_type').$type<SearchEntityType>().notNull(),
    entityId: text('entity_id').notNull(),
    title: text('title').notNull(),
    description: text('description').notNull().default(''),
    hooks: text('hooks').notNull().default(''),
    script: text('script').notNull().default(''),
    caption: text('caption').notNull().default(''),
    notes: text('notes').notNull().default(''),
    keywords: text('keywords').notNull().default(''),
    body: text('body').notNull().default(''),
    /** Copied from the record so results can be filtered and drawn without joins. */
    status: text('status').$type<IdeaStatus>(),
    subtype: text('subtype'),
    color: text('color').$type<LabelColor>(),
    ideaNumber: integer('idea_number'),
    archived: integer('archived', { mode: 'boolean' }).notNull().default(false),
    updatedAt: text('updated_at').notNull(),
  },
  (t) => [
    uniqueIndex('search_documents_entity_unique').on(t.entityType, t.entityId),
    index('search_documents_workspace_idx').on(t.workspaceId, t.entityType),
  ],
);
