import { describe, it, expect } from 'vitest';
import { SizeUtil } from './SizeUtil';

describe('SizeUtil.test', () => {
  it('0/0 -> 0', () => {
    expect(SizeUtil.estimatePercentageWholeNumberResult(0, 0)).toBe(0);
  });

  it('1/100 -> 1', () => {
    expect(SizeUtil.estimatePercentageWholeNumberResult(1, 100)).toBe(1);
  });

  it('5.3/100 -> ', () => {
    expect(SizeUtil.estimatePercentageWholeNumberResult(5.3, 100)).toBe(5);
  });
});
