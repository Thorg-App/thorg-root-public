import { describe, it, expect } from 'vitest';
import { EulaAcceptanceFlowResult } from './EulaAcceptanceFlowResult';

describe('EulaAcceptanceFlowResult', () => {
  it('should create accepted result', () => {
    // WHEN
    const result = EulaAcceptanceFlowResult.accepted();

    // THEN
    expect(result.isAccepted).toBe(true);
  });

  it('should create rejected result', () => {
    // WHEN
    const result = EulaAcceptanceFlowResult.rejected();

    // THEN
    expect(result.isAccepted).toBe(false);
  });
});
