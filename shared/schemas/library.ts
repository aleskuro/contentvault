import { z } from 'zod';
import { DEFAULT_PAGE_SIZE, MAX_PAGE_SIZE, RESEARCH_TYPES, RESOURCE_TYPES } from '../constants';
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
  urlSchema,
} from './common';

const resourceFields = z.object({
  title: requiredText('Title', 300),
  description: optionalText(5_000),
  body: optionalText(100_000),
  url: urlSchema,
  tagIds: idListSchema,
  ideaIds: idListSchema,
  collectionIds: idListSchema,
});

export const createResourceSchema = resourceFields
  .partial()
  .extend({ type: z.enum(RESOURCE_TYPES), title: requiredText('Title', 300) })
  .refine((value) => value.type !== 'url' || Boolean(value.url), { message: 'Enter the web address', path: ['url'] });

export const updateResourceSchema = resourceFields.partial().extend({ type: z.enum(RESOURCE_TYPES).optional() });

/** Fields sent next to the file in a multipart upload. */
export const uploadResourceSchema = z.object({
  title: z.string().trim().max(300).optional(),
  type: z.enum(RESOURCE_TYPES).optional(),
  ideaId: idSchema.optional(),
  collectionId: idSchema.optional(),
});

const researchFields = z.object({
  type: z.enum(RESEARCH_TYPES),
  title: requiredText('Title', 300),
  url: urlSchema,
  source: optionalText(300),
  publishedOn: dateSchema.nullable(),
  description: optionalText(10_000),
  notes: optionalText(100_000),
  keyFindings: textList(100, 2_000),
  tagIds: idListSchema,
  ideaIds: idListSchema,
});

export const createResearchSchema = researchFields
  .partial()
  .extend({ title: requiredText('Title', 300), type: z.enum(RESEARCH_TYPES).default('article') });

export const updateResearchSchema = researchFields.partial();

export const LIBRARY_SORTS = ['updated', 'created', 'title'] as const;

const listFields = {
  q: z.string().trim().max(200).optional(),
  tag: csvParam(idSchema),
  idea: idSchema.optional(),
  linked: booleanParam,
  archived: booleanParam,
  sort: z.enum(LIBRARY_SORTS).default('updated'),
  order: z.enum(['asc', 'desc']).default('desc'),
  page: pageParam,
  pageSize: z.coerce.number().int().min(1).max(MAX_PAGE_SIZE).default(DEFAULT_PAGE_SIZE),
};

export const listResourcesSchema = z.object({ type: csvParam(z.enum(RESOURCE_TYPES)), ...listFields });
export const listResearchSchema = z.object({ type: csvParam(z.enum(RESEARCH_TYPES)), ...listFields });

export const bulkLibrarySchema = z.discriminatedUnion('action', [
  z.object({ action: z.literal('archive'), ids: idListSchema }),
  z.object({ action: z.literal('unarchive'), ids: idListSchema }),
  z.object({ action: z.literal('trash'), ids: idListSchema }),
  z.object({ action: z.literal('restore'), ids: idListSchema }),
  z.object({ action: z.literal('tag'), ids: idListSchema, tagIds: idListSchema }),
]);

export const renameAttachmentSchema = z.object({ fileName: requiredText('File name', 255) });

export type CreateResourceInput = z.input<typeof createResourceSchema>;
export type CreateResourceData = z.output<typeof createResourceSchema>;
export type UpdateResourceInput = z.input<typeof updateResourceSchema>;
export type UpdateResourceData = z.output<typeof updateResourceSchema>;
export type ListResourcesQuery = z.output<typeof listResourcesSchema>;
export type CreateResearchInput = z.input<typeof createResearchSchema>;
export type CreateResearchData = z.output<typeof createResearchSchema>;
export type UpdateResearchInput = z.input<typeof updateResearchSchema>;
export type UpdateResearchData = z.output<typeof updateResearchSchema>;
export type ListResearchQuery = z.output<typeof listResearchSchema>;
export type BulkLibraryInput = z.input<typeof bulkLibrarySchema>;
export type BulkLibraryData = z.output<typeof bulkLibrarySchema>;
