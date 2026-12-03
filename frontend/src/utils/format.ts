import type { Language } from '../api/types';

function localeTag(language: Language): string {
  return language === 'BN' ? 'bn-BD' : 'en-BD';
}

export function formatMoney(amount: number, language: Language): string {
  const formatted = new Intl.NumberFormat(localeTag(language), {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(amount);
  return `৳${formatted}`;
}

export function formatNumber(value: number, language: Language, maxFractionDigits = 2): string {
  return new Intl.NumberFormat(localeTag(language), {
    maximumFractionDigits: maxFractionDigits,
  }).format(value);
}

export function formatDate(isoDate: string, language: Language): string {
  const parts = isoDate.split('-').map(Number);
  if (parts.length !== 3 || parts.some(Number.isNaN)) {
    return isoDate;
  }
  const date = new Date(Date.UTC(parts[0], parts[1] - 1, parts[2]));
  return new Intl.DateTimeFormat(localeTag(language), {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    timeZone: 'UTC',
  }).format(date);
}

export function todayIso(): string {
  return new Date().toISOString().slice(0, 10);
}

/**
 * Safety guard so the Health Guide UI never renders anything matching a drug dose pattern
 * (e.g., "10 ml", "5mg", "৫ মিলি") even if an upstream response included one.
 */
const DOSE_PATTERN =
  /[0-9০-৯]+(?:[.,][0-9০-৯]+)?\s*(?:mg|ml|mcg|µg|cc|iu|units?|g\/kg|mg\/kg|ml\/kg|মিলি|মিগ্রা|এমএল|এমজি|সিসি)(?![a-zA-Z\u0980-\u09FF])/i;

export function containsDosePattern(text: string): boolean {
  return DOSE_PATTERN.test(text);
}

export function sanitizeHealthText(text: string | null | undefined): string | null {
  if (!text) return null;
  return containsDosePattern(text) ? null : text;
}
