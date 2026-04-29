import { z } from 'zod'
import type { TFunction } from 'i18next'

export const createLoginSchema = (t: TFunction) =>
  z.object({
    email: z
      .string()
      .min(1, t('auth.validation.email.required'))
      .email(t('auth.validation.email.invalid')),
    password: z.string().min(1, t('auth.validation.password.required')),
  })

export const createRegisterSchema = (t: TFunction) =>
  z.object({
    firstName: z.string().min(1, t('auth.validation.firstName.required')),
    lastName: z.string().min(1, t('auth.validation.lastName.required')),
    email: z
      .string()
      .min(1, t('auth.validation.email.required'))
      .email(t('auth.validation.email.invalid')),
    password: z
      .string()
      .min(1, t('auth.validation.password.required'))
      .min(8, t('auth.validation.password.min')),
    organizationName: z.string().min(1, t('auth.validation.organizationName.required')),
    organizationType: z.enum(['INDIVIDUAL', 'ORGANIZATION'], {
      error: t('auth.validation.organizationType.required'),
    }),
  })

export const createForgotPasswordSchema = (t: TFunction) =>
  z.object({
    email: z
      .string()
      .min(1, t('auth.validation.email.required'))
      .email(t('auth.validation.email.invalid')),
  })

export const createResetPasswordSchema = (t: TFunction) =>
  z
    .object({
      password: z
        .string()
        .min(1, t('auth.validation.password.required'))
        .min(8, t('auth.validation.password.min')),
      passwordConfirm: z.string().min(1, t('auth.validation.passwordConfirm.required')),
    })
    .refine((data) => data.password === data.passwordConfirm, {
      message: t('auth.validation.passwordConfirm.mismatch'),
      path: ['passwordConfirm'],
    })

export const createChangePasswordSchema = (t: TFunction) =>
  z
    .object({
      currentPassword: z.string().min(1, t('auth.validation.password.required')),
      newPassword: z
        .string()
        .min(1, t('auth.validation.password.required'))
        .min(8, t('auth.validation.password.min')),
      passwordConfirm: z.string().min(1, t('auth.validation.passwordConfirm.required')),
    })
    .refine((data) => data.newPassword === data.passwordConfirm, {
      message: t('auth.validation.passwordConfirm.mismatch'),
      path: ['passwordConfirm'],
    })

export type ChangePasswordFormValues = z.infer<ReturnType<typeof createChangePasswordSchema>>

export type LoginFormValues = z.infer<ReturnType<typeof createLoginSchema>>
export type RegisterFormValues = z.infer<ReturnType<typeof createRegisterSchema>>
export type ForgotPasswordFormValues = z.infer<ReturnType<typeof createForgotPasswordSchema>>
export type ResetPasswordFormValues = z.infer<ReturnType<typeof createResetPasswordSchema>>
