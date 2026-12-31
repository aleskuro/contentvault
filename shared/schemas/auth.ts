import { z } from 'zod';
import { WORKSPACE_ROLES } from '../constants';
import { requiredText } from './common';

export const emailSchema = z.string().trim().toLowerCase().email('Enter a valid email address').max(254);
export const passwordSchema = z
  .string()
  .min(10, 'Use at least 10 characters')
  .max(200, 'Use 200 characters or fewer');

export const registerSchema = z.object({
  name: requiredText('Name', 80),
  email: emailSchema,
  password: passwordSchema,
  workspaceName: z.string().trim().max(80).optional(),
});

export const loginSchema = z.object({
  email: emailSchema,
  password: z.string().min(1, 'Enter your password').max(200),
});

export const updateProfileSchema = z.object({ name: requiredText('Name', 80) });

export const changePasswordSchema = z.object({
  currentPassword: z.string().min(1, 'Enter your current password').max(200),
  newPassword: passwordSchema,
});

export const workspaceSchema = z.object({ name: requiredText('Workspace name', 80) });

export const addMemberSchema = z.object({
  email: emailSchema,
  role: z.enum(WORKSPACE_ROLES).default('editor'),
});

export const updateMemberSchema = z.object({ role: z.enum(WORKSPACE_ROLES) });

export type RegisterInput = z.input<typeof registerSchema>;
export type LoginInput = z.input<typeof loginSchema>;
