import { z } from 'zod';
import { CAMPAIGN_STATUSES } from '../constants';
import { colorSchema, dateSchema, iconSchema, idListSchema, idSchema, optionalText, requiredText } from './common';

export const categorySchema = z.object({
  name: requiredText('Name', 60),
  description: optionalText(500).optional(),
  color: colorSchema.default('slate'),
  icon: iconSchema.default('folder'),
});

export const tagSchema = z.object({
  name: requiredText('Name', 40).transform((value) => value.replace(/^#+/, '').trim()).pipe(z.string().min(1, 'Name is required')),
  color: colorSchema.default('slate'),
});

export const pillarSchema = z.object({
  name: requiredText('Name', 60),
  description: optionalText(1_000).optional(),
  color: colorSchema.default('teal'),
});

export const topicSchema = z.object({
  name: requiredText('Name', 60),
  /** Set for a subtopic. Topics are at most two levels deep. */
  parentId: idSchema.nullable().default(null),
});

export const collectionSchema = z.object({
  name: requiredText('Name', 100),
  description: optionalText(2_000).optional(),
  color: colorSchema.default('slate'),
  icon: iconSchema.default('folder'),
});

const campaignFields = z.object({
  name: requiredText('Name', 100),
  description: optionalText(2_000).optional(),
  goal: optionalText(1_000).optional(),
  status: z.enum(CAMPAIGN_STATUSES).default('planned'),
  startDate: dateSchema.nullable().optional(),
  endDate: dateSchema.nullable().optional(),
  color: colorSchema.default('blue'),
});

export const campaignSchema = campaignFields.refine(
  (value) => !value.startDate || !value.endDate || value.startDate <= value.endDate,
  { message: 'The end date must be on or after the start date', path: ['endDate'] },
);

/** Removes defaults so that a partial update never resets a field the caller left out. */
function patchOf<T extends z.ZodRawShape>(schema: z.ZodObject<T>) {
  const shape = Object.fromEntries(
    Object.entries(schema.shape).map(([key, field]) => [
      key,
      (field instanceof z.ZodDefault ? field.removeDefault() : field).optional(),
    ]),
  );
  return z.object(shape) as unknown as z.ZodObject<{ [K in keyof T]: z.ZodOptional<T[K] extends z.ZodDefault<infer I> ? I : T[K]> }>;
}

export const updateCategorySchema = patchOf(categorySchema);
export const updateTagSchema = patchOf(tagSchema);
export const updatePillarSchema = patchOf(pillarSchema);
export const updateTopicSchema = z.object({ name: requiredText('Name', 60) });
export const updateCollectionSchema = patchOf(collectionSchema);
export const updateCampaignSchema = patchOf(campaignFields);

export const collectionItemsSchema = z.object({
  ideaIds: idListSchema.default([]),
  resourceIds: idListSchema.default([]),
});

export const campaignIdeasSchema = z.object({ ideaIds: idListSchema });

export const reorderSchema = z.object({ ids: idListSchema });

export type CategoryInput = z.input<typeof categorySchema>;
export type TagInput = z.input<typeof tagSchema>;
export type PillarInput = z.input<typeof pillarSchema>;
export type TopicInput = z.input<typeof topicSchema>;
export type CollectionInput = z.input<typeof collectionSchema>;
export type CampaignInput = z.input<typeof campaignSchema>;
