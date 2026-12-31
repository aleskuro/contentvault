import { z } from 'zod';
import {
  CONTENT_FORMATS,
  DEFAULT_PAGE_SIZE,
  DRAFT_FIELDS,
  IDEA_SORTS,
  IDEA_STATUSES,
  MAX_PAGE_SIZE,
  OBJECTIVES,
  PLATFORMS,
  PRIORITIES,
} from '../constants';
import {
  booleanParam,
  csvParam,
  dateSchema,
  idListSchema,
  idSchema,
  optionalText,
  pageParam,
  requiredText,
  textList,
  timeSchema,
} from './common';

const LONG = 100_000;
const MEDIUM = 5_000;

export const ideaTitleSchema = requiredText('Title', 300);

/** Every editable field of an idea except its title. All of them are optional. */
export const ideaFieldsSchema = z.object({
  description: optionalText(MEDIUM * 2),
  status: z.enum(IDEA_STATUSES),
  priority: z.enum(PRIORITIES),

  categoryId: idSchema.nullable(),
  platform: z.enum(PLATFORMS).nullable(),
  format: z.enum(CONTENT_FORMATS).nullable(),
  objective: z.enum(OBJECTIVES).nullable(),

  targetAudience: optionalText(MEDIUM),
  coreMessage: optionalText(MEDIUM),
  audienceProblem: optionalText(MEDIUM),
  angle: optionalText(MEDIUM),
  hook: optionalText(MEDIUM),
  alternativeHooks: textList(50, 1_000),
  talkingPoints: textList(100, 1_000),
  outline: optionalText(LONG),
  script: optionalText(LONG),
  caption: optionalText(MEDIUM * 2),
  callToAction: optionalText(MEDIUM),
  notes: optionalText(LONG),

  dueDate: dateSchema.nullable(),
  scheduledDate: dateSchema.nullable(),
  scheduledTime: timeSchema.nullable(),

  tagIds: idListSchema,
  pillarIds: idListSchema,
  topicIds: idListSchema,
  collectionIds: idListSchema,
  campaignIds: idListSchema,
  relatedIdeaIds: idListSchema,
  researchIds: idListSchema,
  resourceIds: idListSchema,
});

export const createIdeaSchema = ideaFieldsSchema.partial().extend({
  title: ideaTitleSchema,
  templateId: idSchema.optional(),
});

export const updateIdeaSchema = ideaFieldsSchema
  .partial()
  .extend({ title: ideaTitleSchema.optional() })
  .refine((value) => Object.values(value).some((entry) => entry !== undefined), 'Nothing to update');

export const captureIdeasSchema = z.object({
  titles: z.array(ideaTitleSchema).min(1, 'Add at least one idea').max(200, 'Capture up to 200 ideas at a time'),
});

export const moveIdeaSchema = z.object({
  status: z.enum(IDEA_STATUSES),
  /** Idea that should end up directly above. Null means the top of the column. */
  afterId: idSchema.nullable(),
});

const NONE = z.literal('none');

export const ideaFiltersSchema = z.object({
  q: z.string().trim().max(200).optional(),
  status: csvParam(z.enum(IDEA_STATUSES)),
  priority: csvParam(z.enum(PRIORITIES)),
  platform: csvParam(z.union([NONE, z.enum(PLATFORMS)])),
  format: csvParam(z.union([NONE, z.enum(CONTENT_FORMATS)])),
  objective: csvParam(z.union([NONE, z.enum(OBJECTIVES)])),
  category: csvParam(z.union([NONE, idSchema])),
  pillar: csvParam(z.union([NONE, idSchema])),
  tag: csvParam(z.union([NONE, idSchema])),
  topic: csvParam(idSchema),
  campaign: csvParam(z.union([NONE, idSchema])),
  collection: csvParam(idSchema),
  dueFrom: dateSchema.optional(),
  dueTo: dateSchema.optional(),
  scheduledFrom: dateSchema.optional(),
  scheduledTo: dateSchema.optional(),
  scheduled: booleanParam,
  createdFrom: z.string().datetime({ offset: true }).optional(),
});

export const ideaSortSchema = z.object({
  sort: z.enum(IDEA_SORTS).default('updated'),
  order: z.enum(['asc', 'desc']).default('desc'),
});

export const listIdeasSchema = ideaFiltersSchema.merge(ideaSortSchema).extend({
  page: pageParam,
  pageSize: z.coerce.number().int().min(1).max(MAX_PAGE_SIZE).default(DEFAULT_PAGE_SIZE),
});

export const exportIdeasSchema = ideaFiltersSchema.merge(ideaSortSchema).extend({
  /** File type. Named `type` because `format` filters by content format. */
  type: z.enum(['csv', 'json']).default('csv'),
  ids: csvParam(idSchema),
});

const relationPatch = {
  tagIds: idListSchema.optional(),
  pillarIds: idListSchema.optional(),
  collectionIds: idListSchema.optional(),
  campaignIds: idListSchema.optional(),
};

export const bulkIdeasSchema = z.discriminatedUnion('action', [
  z.object({
    action: z.literal('update'),
    ids: idListSchema,
    patch: ideaFieldsSchema
      .pick({
        status: true,
        priority: true,
        categoryId: true,
        platform: true,
        format: true,
        objective: true,
        dueDate: true,
        scheduledDate: true,
      })
      .partial()
      .refine((value) => Object.keys(value).length > 0, 'Nothing to update'),
  }),
  z.object({ action: z.literal('add'), ids: idListSchema, ...relationPatch }),
  z.object({ action: z.literal('remove'), ids: idListSchema, ...relationPatch }),
  z.object({ action: z.literal('duplicate'), ids: idListSchema }),
  z.object({ action: z.literal('archive'), ids: idListSchema }),
  z.object({ action: z.literal('unarchive'), ids: idListSchema }),
  z.object({ action: z.literal('trash'), ids: idListSchema }),
  z.object({ action: z.literal('restore'), ids: idListSchema }),
]);

export const similarIdeasSchema = z.object({
  title: z.string().trim().min(1).max(300),
  excludeId: idSchema.optional(),
});

export const createDraftSchema = z.object({
  field: z.enum(DRAFT_FIELDS),
  label: optionalText(120).optional(),
});

/** Fields a template can prefill. Dates and links to other records are left out on purpose. */
export const templateFieldsSchema = ideaFieldsSchema
  .omit({
    status: true,
    dueDate: true,
    scheduledDate: true,
    scheduledTime: true,
    relatedIdeaIds: true,
    researchIds: true,
    resourceIds: true,
    collectionIds: true,
    campaignIds: true,
  })
  .partial();

export const templateSchema = z.object({
  name: requiredText('Name', 120),
  description: optionalText(500).optional(),
  fields: templateFieldsSchema,
});

export const updateTemplateSchema = templateSchema.partial();

export const templateFromIdeaSchema = z.object({
  ideaId: idSchema,
  name: requiredText('Name', 120),
  description: optionalText(500).optional(),
});

export type CreateIdeaInput = z.input<typeof createIdeaSchema>;
export type CreateIdeaData = z.output<typeof createIdeaSchema>;
export type UpdateIdeaInput = z.input<typeof updateIdeaSchema>;
export type UpdateIdeaData = z.output<typeof updateIdeaSchema>;
export type IdeaFilters = z.output<typeof ideaFiltersSchema>;
export type ListIdeasQuery = z.output<typeof listIdeasSchema>;
export type BulkIdeasInput = z.input<typeof bulkIdeasSchema>;
export type BulkIdeasData = z.output<typeof bulkIdeasSchema>;
export type TemplateFields = z.output<typeof templateFieldsSchema>;
export type TemplateInput = z.input<typeof templateSchema>;
