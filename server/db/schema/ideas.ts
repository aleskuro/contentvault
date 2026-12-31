import { sql } from 'drizzle-orm';
import {
  check,
  index,
  integer,
  primaryKey,
  real,
  sqliteTable,
  text,
  uniqueIndex,
} from 'drizzle-orm/sqlite-core';
import type { ContentFormat, DraftField, IdeaStatus, Objective, Platform, Priority } from '../../../shared/constants';
import type { TemplateFields } from '../../../shared/schemas/ideas';
import { users, workspaces } from './accounts';
import { createdAt, jsonList, now, primaryId, updatedAt } from './columns';
import { campaigns, categories, collections, contentPillars, tags, topics } from './organization';

export const ideas = sqliteTable(
  'ideas',
  {
    id: primaryId(),
    workspaceId: text('workspace_id')
      .notNull()
      .references(() => workspaces.id, { onDelete: 'cascade' }),
    /** Sequential per workspace. Shown to people as "CV-42". */
    number: integer('number').notNull(),
    title: text('title').notNull(),
    description: text('description'),

    status: text('status').$type<IdeaStatus>().notNull().default('inbox'),
    /** Where to return to when the idea leaves the archive. */
    previousStatus: text('previous_status').$type<IdeaStatus>(),
    priority: text('priority').$type<Priority>().notNull().default('none'),
    /** Order inside a board column. Fractional, so a move updates one row. */
    position: real('position').notNull().default(0),

    categoryId: text('category_id').references(() => categories.id, { onDelete: 'set null' }),
    platform: text('platform').$type<Platform>(),
    format: text('format').$type<ContentFormat>(),
    objective: text('objective').$type<Objective>(),

    targetAudience: text('target_audience'),
    coreMessage: text('core_message'),
    audienceProblem: text('audience_problem'),
    angle: text('angle'),
    hook: text('hook'),
    alternativeHooks: jsonList('alternative_hooks'),
    talkingPoints: jsonList('talking_points'),
    outline: text('outline'),
    script: text('script'),
    caption: text('caption'),
    callToAction: text('call_to_action'),
    notes: text('notes'),

    /** Wall-clock dates without a timezone: "9:00 on 5 January" wherever you are. */
    dueDate: text('due_date'),
    scheduledDate: text('scheduled_date'),
    scheduledTime: text('scheduled_time'),
    publishedAt: text('published_at'),

    createdBy: text('created_by').references(() => users.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
    deletedAt: text('deleted_at'),
  },
  (t) => [
    uniqueIndex('ideas_number_unique').on(t.workspaceId, t.number),
    index('ideas_board_idx').on(t.workspaceId, t.deletedAt, t.status, t.position),
    index('ideas_updated_idx').on(t.workspaceId, t.deletedAt, t.updatedAt),
    index('ideas_created_idx').on(t.workspaceId, t.deletedAt, t.createdAt),
    index('ideas_scheduled_idx').on(t.workspaceId, t.scheduledDate),
    index('ideas_due_idx').on(t.workspaceId, t.dueDate),
    index('ideas_category_idx').on(t.categoryId),
    check(
      'ideas_status_check',
      sql`${t.status} in ('inbox', 'backlog', 'researching', 'developing', 'ready', 'in_production', 'published', 'archived')`,
    ),
    check('ideas_priority_check', sql`${t.priority} in ('none', 'low', 'medium', 'high', 'urgent')`),
  ],
);

const ideaId = () =>
  text('idea_id')
    .notNull()
    .references(() => ideas.id, { onDelete: 'cascade' });

export const ideaTags = sqliteTable(
  'idea_tags',
  {
    ideaId: ideaId(),
    tagId: text('tag_id')
      .notNull()
      .references(() => tags.id, { onDelete: 'cascade' }),
  },
  (t) => [primaryKey({ columns: [t.ideaId, t.tagId] }), index('idea_tags_tag_idx').on(t.tagId)],
);

export const ideaPillars = sqliteTable(
  'idea_pillars',
  {
    ideaId: ideaId(),
    pillarId: text('pillar_id')
      .notNull()
      .references(() => contentPillars.id, { onDelete: 'cascade' }),
  },
  (t) => [primaryKey({ columns: [t.ideaId, t.pillarId] }), index('idea_pillars_pillar_idx').on(t.pillarId)],
);

export const ideaTopics = sqliteTable(
  'idea_topics',
  {
    ideaId: ideaId(),
    topicId: text('topic_id')
      .notNull()
      .references(() => topics.id, { onDelete: 'cascade' }),
  },
  (t) => [primaryKey({ columns: [t.ideaId, t.topicId] }), index('idea_topics_topic_idx').on(t.topicId)],
);

export const collectionIdeas = sqliteTable(
  'collection_ideas',
  {
    collectionId: text('collection_id')
      .notNull()
      .references(() => collections.id, { onDelete: 'cascade' }),
    ideaId: ideaId(),
    position: integer('position').notNull().default(0),
    addedAt: text('added_at').notNull().$defaultFn(now),
  },
  (t) => [primaryKey({ columns: [t.collectionId, t.ideaId] }), index('collection_ideas_idea_idx').on(t.ideaId)],
);

export const campaignIdeas = sqliteTable(
  'campaign_ideas',
  {
    campaignId: text('campaign_id')
      .notNull()
      .references(() => campaigns.id, { onDelete: 'cascade' }),
    ideaId: ideaId(),
  },
  (t) => [primaryKey({ columns: [t.campaignId, t.ideaId] }), index('campaign_ideas_idea_idx').on(t.ideaId)],
);

/** Undirected link between two ideas. The smaller ID is always stored first. */
export const ideaRelations = sqliteTable(
  'idea_relations',
  {
    ideaAId: text('idea_a_id')
      .notNull()
      .references(() => ideas.id, { onDelete: 'cascade' }),
    ideaBId: text('idea_b_id')
      .notNull()
      .references(() => ideas.id, { onDelete: 'cascade' }),
    createdAt: createdAt(),
  },
  (t) => [
    primaryKey({ columns: [t.ideaAId, t.ideaBId] }),
    index('idea_relations_b_idx').on(t.ideaBId),
    check('idea_relations_order_check', sql`${t.ideaAId} < ${t.ideaBId}`),
  ],
);

/** Saved versions of an idea's written content. */
export const contentDrafts = sqliteTable(
  'content_drafts',
  {
    id: primaryId(),
    workspaceId: text('workspace_id')
      .notNull()
      .references(() => workspaces.id, { onDelete: 'cascade' }),
    ideaId: ideaId(),
    field: text('field').$type<DraftField>().notNull(),
    label: text('label'),
    body: text('body').notNull(),
    createdBy: text('created_by').references(() => users.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
  },
  (t) => [index('content_drafts_idea_idx').on(t.ideaId, t.field, t.createdAt)],
);

export const ideaTemplates = sqliteTable(
  'idea_templates',
  {
    id: primaryId(),
    workspaceId: text('workspace_id')
      .notNull()
      .references(() => workspaces.id, { onDelete: 'cascade' }),
    name: text('name').notNull(),
    description: text('description'),
    fields: text('fields', { mode: 'json' }).$type<TemplateFields>().notNull(),
    createdBy: text('created_by').references(() => users.id, { onDelete: 'set null' }),
    createdAt: createdAt(),
    updatedAt: updatedAt(),
  },
  (t) => [uniqueIndex('idea_templates_name_unique').on(t.workspaceId, sql`lower(${t.name})`)],
);

export const recentViews = sqliteTable(
  'recent_views',
  {
    userId: text('user_id')
      .notNull()
      .references(() => users.id, { onDelete: 'cascade' }),
    ideaId: ideaId(),
    workspaceId: text('workspace_id')
      .notNull()
      .references(() => workspaces.id, { onDelete: 'cascade' }),
    viewedAt: text('viewed_at').notNull().$defaultFn(now),
  },
  (t) => [
    primaryKey({ columns: [t.userId, t.ideaId] }),
    index('recent_views_user_idx').on(t.userId, t.workspaceId, t.viewedAt),
  ],
);
