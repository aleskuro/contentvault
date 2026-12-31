import { sql } from 'drizzle-orm';
import { check, index, integer, primaryKey, sqliteTable, text, uniqueIndex } from 'drizzle-orm/sqlite-core';
import type { ResearchType, ResourceType } from '../../../shared/constants';
import { users, workspaces } from './accounts';
import { createdAt, jsonList, now, primaryId, updatedAt } from './columns';
import { ideas } from './ideas';
import { collections, tags } from './organization';

export const resources = sqliteTable(
  'resources',
  {
    id: primaryId(),
    workspaceId: text('workspace_id')
      .notNull()
      .references(() => workspaces.id, { onDelete: 'cascade' }),
    type: text('type').$type<ResourceType>().notNull(),
    title: text('title').notNull(),
    description: text('description'),
    /** Written content for scripts, hooks, captions and other text types. */
    body: text('body'),
    url: text('url'),
    createdBy: text('created_by').references(() => users.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    archivedAt: text('archived_at'),
    deletedAt: text('deleted_at'),
  },
  (t) => [
    index('resources_list_idx').on(t.workspaceId, t.deletedAt, t.archivedAt, t.updatedAt),
    index('resources_type_idx').on(t.workspaceId, t.type),
  ],
);

export const researchRecords = sqliteTable(
  'research_records',
  {
    id: primaryId(),
    workspaceId: text('workspace_id')
      .notNull()
      .references(() => workspaces.id, { onDelete: 'cascade' }),
    type: text('type').$type<ResearchType>().notNull(),
    title: text('title').notNull(),
    url: text('url'),
    source: text('source'),
    publishedOn: text('published_on'),
    description: text('description'),
    notes: text('notes'),
    keyFindings: jsonList('key_findings'),
    createdBy: text('created_by').references(() => users.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    archivedAt: text('archived_at'),
    deletedAt: text('deleted_at'),
  },
  (t) => [
    index('research_list_idx').on(t.workspaceId, t.deletedAt, t.archivedAt, t.updatedAt),
    index('research_type_idx').on(t.workspaceId, t.type),
  ],
);

/** File metadata. The bytes are on disk under `storageKey`. */
export const attachments = sqliteTable(
  'attachments',
  {
    id: primaryId(),
    workspaceId: text('workspace_id')
      .notNull()
      .references(() => workspaces.id, { onDelete: 'cascade' }),
    resourceId: text('resource_id').references(() => resources.id, { onDelete: 'cascade' }),
    researchId: text('research_id').references(() => researchRecords.id, { onDelete: 'cascade' }),
    fileName: text('file_name').notNull(),
    storageKey: text('storage_key').notNull(),
    mimeType: text('mime_type').notNull(),
    sizeBytes: integer('size_bytes').notNull(),
    createdBy: text('created_by').references(() => users.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
  },
  (t) => [
    uniqueIndex('attachments_storage_key_unique').on(t.storageKey),
    /** A resource holds one file. A research record can hold many. */
    uniqueIndex('attachments_resource_unique').on(t.resourceId),
    index('attachments_research_idx').on(t.researchId),
    index('attachments_workspace_idx').on(t.workspaceId),
    check('attachments_owner_check', sql`(${t.resourceId} is null) <> (${t.researchId} is null)`),
  ],
);

export const resourceTags = sqliteTable(
  'resource_tags',
  {
    resourceId: text('resource_id')
      .notNull()
      .references(() => resources.id, { onDelete: 'cascade' }),
    tagId: text('tag_id')
      .notNull()
      .references(() => tags.id, { onDelete: 'cascade' }),
  },
  (t) => [primaryKey({ columns: [t.resourceId, t.tagId] }), index('resource_tags_tag_idx').on(t.tagId)],
);

export const researchTags = sqliteTable(
  'research_tags',
  {
    researchId: text('research_id')
      .notNull()
      .references(() => researchRecords.id, { onDelete: 'cascade' }),
    tagId: text('tag_id')
      .notNull()
      .references(() => tags.id, { onDelete: 'cascade' }),
  },
  (t) => [primaryKey({ columns: [t.researchId, t.tagId] }), index('research_tags_tag_idx').on(t.tagId)],
);

export const ideaResources = sqliteTable(
  'idea_resources',
  {
    ideaId: text('idea_id')
      .notNull()
      .references(() => ideas.id, { onDelete: 'cascade' }),
    resourceId: text('resource_id')
      .notNull()
      .references(() => resources.id, { onDelete: 'cascade' }),
    addedAt: text('added_at').notNull().$defaultFn(now),
  },
  (t) => [primaryKey({ columns: [t.ideaId, t.resourceId] }), index('idea_resources_resource_idx').on(t.resourceId)],
);

export const ideaResearch = sqliteTable(
  'idea_research',
  {
    ideaId: text('idea_id')
      .notNull()
      .references(() => ideas.id, { onDelete: 'cascade' }),
    researchId: text('research_id')
      .notNull()
      .references(() => researchRecords.id, { onDelete: 'cascade' }),
    addedAt: text('added_at').notNull().$defaultFn(now),
  },
  (t) => [primaryKey({ columns: [t.ideaId, t.researchId] }), index('idea_research_research_idx').on(t.researchId)],
);

export const collectionResources = sqliteTable(
  'collection_resources',
  {
    collectionId: text('collection_id')
      .notNull()
      .references(() => collections.id, { onDelete: 'cascade' }),
    resourceId: text('resource_id')
      .notNull()
      .references(() => resources.id, { onDelete: 'cascade' }),
    position: integer('position').notNull().default(0),
    addedAt: text('added_at').notNull().$defaultFn(now),
  },
  (t) => [
    primaryKey({ columns: [t.collectionId, t.resourceId] }),
    index('collection_resources_resource_idx').on(t.resourceId),
  ],
);
