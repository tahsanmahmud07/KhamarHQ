import { z } from 'zod';

const isoDate = z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'validation.date');

export const loginSchema = z.object({
  email: z.string().trim().email('validation.email'),
  password: z.string().min(8, 'validation.passwordMin'),
});

export const registerSchema = z.object({
  name: z.string().trim().min(1, 'validation.required'),
  email: z.string().trim().email('validation.email'),
  password: z.string().min(8, 'validation.passwordMin'),
});

export const createFarmSchema = z.object({
  name: z.string().trim().min(1, 'validation.required'),
  goal: z.enum(['DAIRY', 'BEEF', 'QURBANI', 'GOAT_MEAT']),
  budget: z.coerce.number().min(0, 'validation.nonNegative'),
});

export const roadmapSchema = z.object({
  budget: z.coerce.number().positive('validation.positive'),
  startDate: isoDate,
});

export const createAnimalSchema = z.object({
  species: z.enum(['COW', 'GOAT', 'SHEEP']),
  name: z.string().trim().min(1, 'validation.required'),
  ageMonths: z.coerce.number().int().min(0, 'validation.nonNegative'),
  weightKg: z.coerce.number().positive('validation.positive'),
  goal: z.enum(['DAIRY', 'BEEF', 'QURBANI', 'GOAT_MEAT']),
  acquiredOn: isoDate,
});

export const logWeightSchema = z.object({
  date: isoDate,
  kg: z.coerce.number().positive('validation.positive'),
});

export const healthRecordSchema = z.object({
  symptom: z.string().trim().min(1, 'validation.required'),
  date: isoDate,
  severity: z.enum(['MILD', 'MODERATE', 'EMERGENCY']),
  note: z.string().optional(),
});

export const transactionSchema = z.object({
  type: z.enum(['EXPENSE', 'INCOME']),
  category: z.enum([
    'PURCHASE',
    'FEED',
    'MEDICINE',
    'VACCINE',
    'LABOR',
    'SHED',
    'EQUIPMENT',
    'SALE',
    'MILK_SALE',
    'OTHER',
  ]),
  amount: z.coerce.number().positive('validation.positive'),
  date: isoDate,
  animalId: z.string().optional(),
  note: z.string().optional(),
});

export const roiSchema = z.object({
  purchase: z.coerce.number().min(0, 'validation.nonNegative'),
  shed: z.coerce.number().min(0, 'validation.nonNegative'),
  equipment: z.coerce.number().min(0, 'validation.nonNegative'),
  otherSetup: z.coerce.number().min(0, 'validation.nonNegative'),
  feed: z.coerce.number().min(0, 'validation.nonNegative'),
  labor: z.coerce.number().min(0, 'validation.nonNegative'),
  medicine: z.coerce.number().min(0, 'validation.nonNegative'),
  other: z.coerce.number().min(0, 'validation.nonNegative'),
  expectedUnits: z.coerce.number().min(0, 'validation.nonNegative'),
  pricePerUnit: z.coerce.number().min(0, 'validation.nonNegative'),
  horizonMonths: z.coerce.number().int().positive('validation.positive'),
});

export const qurbaniSchema = z.object({
  animalId: z.string().min(1, 'validation.required'),
  targetKg: z.coerce.number().positive('validation.positive'),
  targetDate: isoDate,
});

export const assistantSchema = z.object({
  question: z.string().trim().min(1, 'validation.required'),
});
