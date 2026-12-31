import { z } from 'zod';
import { LABEL_COLORS, LABEL_ICONS, MAX_BULK_IDS } from '../constants';

export const idSchema = z.string().uuid('Not a valid ID');
export const idListSchema = z.array(idSchema).max(MAX_BULK_IDS).transform((ids) => [...new Set(ids)]);

/** Optional text: trims the ends and stores blank input as null. */
export function optionalText(max: number) {
  return z
    .string()
    .max(max, `Must be ${max.toLocaleString('en-US')} characters or fewer`)
    .transform((value) => (value.trim() === '' ? null : value))
    .nullable();
}

export function requiredText(label: string, max: number) {
  return z
    .string({ required_error: `${label} is required` })
    .trim()
    .min(1, `${label} is required`)
    .max(max, `${label} must be ${max.toLocaleString('en-US')} characters or fewer`);
}

/** List of short text entries. Blank rows are dropped. */
export function textList(maxItems: number, maxLength: number) {
  return z
    .array(z.string().max(maxLength, `Each entry must be ${maxLength} characters or fewer`))
    .max(maxItems, `Up to ${maxItems} entries`)
    .transform((items) => items.map((item) => item.trim()).filter(Boolean));
}

function isRealDate(value: string): boolean {
  const [year, month, day] = value.split('-').map(Number) as [number, number, number];
  const date = new Date(Date.UTC(year, month - 1, day));
  return date.getUTCFullYear() === year && date.getUTCMonth() === month - 1 && date.getUTCDate() === day;
}

/** Calendar date without a timezone, "YYYY-MM-DD". */
export const dateSchema = z
  .string()
  .regex(/^\d{4}-\d{2}-\d{2}$/, 'Use the format YYYY-MM-DD')
  .refine(isRealDate, 'That date does not exist');

/** Wall-clock time without a timezone, "HH:mm". */
export const timeSchema = z.string().regex(/^([01]\d|2[0-3]):[0-5]\d$/, 'Use the format HH:MM');

/**
 * Web address. Adds https:// when the scheme is missing and rejects anything
 * that is not http(s), so stored links can never be javascript: or data: URLs.
 */
export const urlSchema = z
  .string()
  .trim()
  .max(2048, 'URL must be 2,048 characters or fewer')
  .transform((value) => (value === '' ? null : /^[a-z][a-z\d+.-]*:/i.test(value) && !/^[^/:]+:\d+/.test(value) ? value : `https://${value}`))
  .superRefine((value, ctx) => {
    if (value === null) return;
    try {
      const url = new URL(value);
      if (url.protocol !== 'http:' && url.protocol !== 'https:') throw new Error('scheme');
      if (!url.hostname.includes('.') && url.hostname !== 'localhost') throw new Error('host');
    } catch {
      ctx.addIssue({ code: z.ZodIssueCode.custom, message: 'Enter a valid http or https address' });
    }
  })
  .nullable();

export const colorSchema = z.enum(LABEL_COLORS);
export const iconSchema = z.enum(LABEL_ICONS);

/** Query-string list: accepts "a,b" or repeated keys. */
export function csvParam<T extends z.ZodTypeAny>(item: T) {
  return z.preprocess((value) => {
    if (value === undefined || value === '') return undefined;
    const raw = Array.isArray(value) ? value : [value];
    return raw.flatMap((part) => String(part).split(',')).map((part) => part.trim()).filter(Boolean);
  }, z.array(item).optional());
}

/** Query-string flag: "true"/"1" and "false"/"0". */
export const booleanParam = z.preprocess((value) => {
  if (value === undefined || value === '') return undefined;
  if (value === 'true' || value === '1' || value === true) return true;
  if (value === 'false' || value === '0' || value === false) return false;
  return value;
}, z.boolean().optional());

export const pageParam = z.coerce.number().int().min(1).default(1);
