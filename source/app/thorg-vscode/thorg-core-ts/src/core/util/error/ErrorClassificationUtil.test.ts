import { describe, it, expect } from 'vitest';
import { ErrorClassificationUtil } from './ErrorClassificationUtil';

describe('ErrorClassificationUtil', () => {
  describe('isConnectionRefusedError', () => {
    it('should return true for error with ECONNREFUSED in message (uppercase)', () => {
      const error = new Error('connect ECONNREFUSED 127.0.0.1:8080');
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(true);
    });

    it('should return true for error with econnrefused in message (lowercase)', () => {
      const error = new Error('connection error: econnrefused at localhost');
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(true);
    });

    it('should return true for error with "connection refused" in message', () => {
      const error = new Error('Connection refused by server');
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(true);
    });

    it('should return true for axios-like error with code ECONNREFUSED', () => {
      const error = Object.assign(new Error('Request failed'), {
        code: 'ECONNREFUSED',
      });
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(true);
    });

    it('should return true for axios-like error with ECONNREFUSED in cause', () => {
      const causeError = new Error('ECONNREFUSED');
      Object.assign(causeError, { code: 'ECONNREFUSED' });

      const error = Object.assign(new Error('Request failed'), {
        cause: causeError,
      });
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(true);
    });

    it('should return true for error with both code and message indicators', () => {
      const error = Object.assign(new Error('connect ECONNREFUSED 127.0.0.1:8080'), {
        code: 'ECONNREFUSED',
      });
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(true);
    });

    it('should return false for non-Error objects', () => {
      expect(ErrorClassificationUtil.isConnectionRefusedError('string error')).toBe(false);
      expect(ErrorClassificationUtil.isConnectionRefusedError(null)).toBe(false);
      expect(ErrorClassificationUtil.isConnectionRefusedError(undefined)).toBe(false);
      expect(ErrorClassificationUtil.isConnectionRefusedError(42)).toBe(false);
      expect(ErrorClassificationUtil.isConnectionRefusedError({})).toBe(false);
    });

    it('should return false for Error with different error code', () => {
      const error = Object.assign(new Error('Network error'), {
        code: 'ETIMEDOUT',
      });
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(false);
    });

    it('should return false for Error with unrelated message', () => {
      const error = new Error('Something else went wrong');
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(false);
    });

    it('should return false for Error with cause that has different code', () => {
      const causeError = new Error('Timeout');
      Object.assign(causeError, { code: 'ETIMEDOUT' });

      const error = Object.assign(new Error('Request failed'), {
        cause: causeError,
      });
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(false);
    });

    it('should handle edge case of empty error message', () => {
      const error = new Error('');
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(false);
    });

    it('should handle case-insensitive matching for "CONNECTION REFUSED"', () => {
      const error = new Error('CONNECTION REFUSED');
      expect(ErrorClassificationUtil.isConnectionRefusedError(error)).toBe(true);
    });
  });
});
