import { describe, expect, it } from 'vitest';
import { formatNumber, shortId } from '@/lib/format';

describe('format helpers', () => {
  it('formats counts', () => {
    expect(formatNumber(0)).toBe('0');
    expect(formatNumber(1200)).toContain('1');
  });

  it('shortens ids', () => {
    expect(shortId('12345678-90ab-cdef')).toBe('12345678');
    expect(shortId(null)).toBe('—');
  });
});
