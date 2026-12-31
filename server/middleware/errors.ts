import type { ErrorRequestHandler, RequestHandler } from 'express';
import { MulterError } from 'multer';
import { ZodError } from 'zod';
import type { ApiErrorBody } from '@shared/types';
import { AppError, notFound, sqliteCode } from '../lib/errors';

function fromZod(error: ZodError): AppError {
  const fields: Record<string, string> = {};
  for (const issue of error.issues) {
    const path = issue.path.join('.') || 'form';
    fields[path] ??= issue.message;
  }
  const first = Object.values(fields)[0] ?? 'Check the highlighted fields';
  return new AppError(400, 'invalid_request', first, fields);
}

function translate(error: unknown): AppError | null {
  if (error instanceof AppError) return error;
  if (error instanceof ZodError) return fromZod(error);
  if (error instanceof MulterError) {
    return error.code === 'LIMIT_FILE_SIZE'
      ? new AppError(413, 'file_too_large', 'That file is larger than the upload limit')
      : new AppError(400, 'invalid_upload', 'That upload could not be read');
  }
  const { type } = (error ?? {}) as { type?: unknown };
  if (type === 'entity.too.large') return new AppError(413, 'too_large', 'That request is too large');
  if (type === 'entity.parse.failed') return new AppError(400, 'invalid_json', 'The request body is not valid JSON');
  switch (sqliteCode(error)) {
    case 'SQLITE_CONSTRAINT_UNIQUE':
    case 'SQLITE_CONSTRAINT_PRIMARYKEY':
      return new AppError(409, 'conflict', 'That already exists');
    case 'SQLITE_CONSTRAINT_FOREIGNKEY':
      return new AppError(409, 'conflict', 'A linked record no longer exists');
    default:
      return null;
  }
}

export const unknownRoute: RequestHandler = (_req, _res, next) => next(notFound('Endpoint'));

export const handleErrors: ErrorRequestHandler = (error, req, res, next) => {
  if (res.headersSent) return next(error);
  let known = translate(error);
  if (!known) {
    console.error(`${req.method} ${req.originalUrl} failed`, error);
    known = new AppError(500, 'server_error', 'Something went wrong on the server. Try again.');
  }
  const body: ApiErrorBody = { error: { code: known.code, message: known.message, fields: known.fields } };
  res.status(known.status).json(body);
};
