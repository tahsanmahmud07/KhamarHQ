import { describe, expect, it } from 'vitest';
import {
  createAnimalSchema,
  createFarmSchema,
  loginSchema,
  qurbaniSchema,
  registerSchema,
  transactionSchema,
} from '../validation/schemas';

describe('Zod form validation schemas', () => {
  it('validates login and register rules (valid email, password >= 8)', () => {
    expect(loginSchema.safeParse({ email: 'bad-email', password: 'short' }).success).toBe(false);
    expect(loginSchema.safeParse({ email: 'a@b.com', password: 'password123' }).success).toBe(true);
    expect(
      registerSchema.safeParse({ name: '', email: 'a@b.com', password: 'password123' }).success,
    ).toBe(false);
  });

  it('validates farm, animal, transaction, and qurbani inputs', () => {
    expect(createFarmSchema.safeParse({ name: 'My Farm', goal: 'DAIRY', budget: -10 }).success).toBe(
      false,
    );
    expect(
      createAnimalSchema.safeParse({
        species: 'COW',
        name: 'Lali',
        ageMonths: 12,
        weightKg: 0,
        goal: 'DAIRY',
        acquiredOn: '2026-06-01',
      }).success,
    ).toBe(false);
    expect(
      transactionSchema.safeParse({
        type: 'EXPENSE',
        category: 'FEED',
        amount: 500,
        date: '2026-06-01',
      }).success,
    ).toBe(true);
    expect(
      qurbaniSchema.safeParse({
        animalId: 'a1',
        targetKg: 350,
        targetDate: 'not-a-date',
      }).success,
    ).toBe(false);
  });
});
