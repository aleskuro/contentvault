import { z } from 'zod';
import { CALENDAR_ENTRY_TYPES, IDEA_STATUSES, PLATFORMS, SEARCH_ENTITY_TYPES } from '../constants';
import { booleanParam, csvParam, dateSchema, idSchema, optionalText, requiredText, timeSchema } from './common';
import { ideaFiltersSchema } from './ideas';

const entryFields = z.object({
  title: requiredText('Title', 200),
  type: z.enum(CALENDAR_ENTRY_TYPES),
  date: dateSchema,
  time: timeSchema.nullable(),
  platform: z.enum(PLATFORMS).nullable(),
  notes: optionalText(5_000),
  ideaId: idSchema.nullable(),
  completed: z.boolean(),
});

export const createCalendarEntrySchema = entryFields
  .partial()
  .extend({ title: requiredText('Title', 200), date: dateSchema, type: z.enum(CALENDAR_ENTRY_TYPES).default('task') });

export const updateCalendarEntrySchema = entryFields.partial();

export const calendarQuerySchema = ideaFiltersSchema
  .omit({ scheduledFrom: true, scheduledTo: true, scheduled: true, dueFrom: true, dueTo: true })
  .extend({ from: dateSchema, to: dateSchema, includeDue: booleanParam });

export const SEARCH_SORTS = ['relevance', 'updated', 'title'] as const;

export const searchQuerySchema = z.object({
  q: z.string().trim().max(200).default(''),
  type: csvParam(z.enum(SEARCH_ENTITY_TYPES)),
  status: csvParam(z.enum(IDEA_STATUSES)),
  tag: csvParam(idSchema),
  includeArchived: booleanParam,
  sort: z.enum(SEARCH_SORTS).default('relevance'),
  limit: z.coerce.number().int().min(1).max(100).default(30),
  offset: z.coerce.number().int().min(0).default(0),
});

export const SAVED_VIEW_SCOPES = ['ideas', 'search', 'library', 'research'] as const;
export type SavedViewScope = (typeof SAVED_VIEW_SCOPES)[number];

export const savedViewSchema = z.object({
  name: requiredText('Name', 60),
  scope: z.enum(SAVED_VIEW_SCOPES),
  /** The page's query string, without the leading "?". */
  query: z.string().max(4_000),
});

export const updateSavedViewSchema = savedViewSchema.pick({ name: true, query: true }).partial();

export const trashItemSchema = z.object({ type: z.enum(['idea', 'resource', 'research']), id: idSchema });
export const trashItemsSchema = z.object({ items: z.array(trashItemSchema).min(1).max(1000) });

export const dashboardQuerySchema = z.object({
  /** The viewer's local date, so "today" and "overdue" follow their clock. */
  today: dateSchema,
  /** Start of the viewer's local week as an instant. */
  weekStart: z.string().datetime({ offset: true }),
});

export type CreateCalendarEntryInput = z.input<typeof createCalendarEntrySchema>;
export type UpdateCalendarEntryInput = z.input<typeof updateCalendarEntrySchema>;
export type CalendarQuery = z.output<typeof calendarQuerySchema>;
export type SearchQuery = z.output<typeof searchQuerySchema>;
export type SavedViewInput = z.input<typeof savedViewSchema>;
export type TrashItem = z.output<typeof trashItemSchema>;
