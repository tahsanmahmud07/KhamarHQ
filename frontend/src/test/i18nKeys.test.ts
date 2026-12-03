import { describe, expect, it } from 'vitest';
import en from '../i18n/en.json';
import bn from '../i18n/bn.json';

function flattenKeys(obj: Record<string, unknown>, prefix = ''): string[] {
  const keys: string[] = [];
  for (const [k, v] of Object.entries(obj)) {
    const full = prefix ? `${prefix}.${k}` : k;
    if (v && typeof v === 'object' && !Array.isArray(v)) {
      keys.push(...flattenKeys(v as Record<string, unknown>, full));
    } else {
      keys.push(full);
    }
  }
  return keys.sort();
}

describe('i18n message bundles', () => {
  it('en.json and bn.json have identical key sets', () => {
    const enKeys = flattenKeys(en as Record<string, unknown>);
    const bnKeys = flattenKeys(bn as Record<string, unknown>);

    const missingInBn = enKeys.filter((k) => !bnKeys.includes(k));
    const missingInEn = bnKeys.filter((k) => !enKeys.includes(k));

    expect(missingInBn).toEqual([]);
    expect(missingInEn).toEqual([]);
  });
});
