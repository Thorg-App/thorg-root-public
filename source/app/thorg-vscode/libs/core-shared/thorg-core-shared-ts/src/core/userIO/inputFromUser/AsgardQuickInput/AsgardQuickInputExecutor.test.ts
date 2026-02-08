import { describe, it, expect } from 'vitest';
import { NoOpQuickInputExecutor } from './AsgardQuickInputExecutor';
import { NoOpAsgardQuickInputValidator } from '../common';

describe('AsgardQuickInputExecutor', () => {
  describe('NoOpQuickInputExecutor', () => {
    it('should return cancelled result when no mock value provided', async () => {
      const executor = new NoOpQuickInputExecutor();

      const result = await executor.execute({
        prompt: 'Enter value',
      });

      expect(result.cancelled).toBe(true);
      expect(result.value).toBeUndefined();
    });

    it('should return mock value when provided', async () => {
      const mockValue = 'test-value';
      const executor = new NoOpQuickInputExecutor(mockValue);

      const result = await executor.execute({
        prompt: 'Enter value',
      });

      expect(result.cancelled).toBe(false);
      expect(result.value).toBe(mockValue);
    });

    it('should handle validator in options', async () => {
      const mockValue = 'test';
      const executor = new NoOpQuickInputExecutor(mockValue);
      const validator = new NoOpAsgardQuickInputValidator();

      const result = await executor.execute({
        prompt: 'Enter value',
        validator,
      });

      expect(result.cancelled).toBe(false);
      expect(result.value).toBe(mockValue);
    });
  });
});
