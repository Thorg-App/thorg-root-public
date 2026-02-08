import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { WebviewInitializationDataExtractor } from './WebviewInitializationDataExtractor';
import { ThorgTabInitData } from './types';
import { ServerBaseUrl } from '@thorg/core-shared';

// Mock DOM for testing
const mockElement = {
  textContent: null as string | null,
};

const mockDocument = {
  getElementById: vi.fn(),
};

// Set up global document mock
Object.defineProperty(global, 'document', {
  value: mockDocument,
  writable: true,
});

describe('WebviewInitializationDataExtractor', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockElement.textContent = null;
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  describe('extract', () => {
    it('should return success false when element is not found', () => {
      mockDocument.getElementById.mockReturnValue(null);

      const result = WebviewInitializationDataExtractor.extract();

      expect(result.success).toBe(false);
      expect(result.error).toContain('not found');
      expect(result.data).toBeUndefined();
    });

    it('should return success false when element is empty', () => {
      mockElement.textContent = '';
      mockDocument.getElementById.mockReturnValue(mockElement);

      const result = WebviewInitializationDataExtractor.extract();

      expect(result.success).toBe(false);
      expect(result.error).toContain('empty');
      expect(result.data).toBeUndefined();
    });

    it('should return success false for invalid JSON', () => {
      mockElement.textContent = 'invalid json';
      mockDocument.getElementById.mockReturnValue(mockElement);

      const result = WebviewInitializationDataExtractor.extract();

      expect(result.success).toBe(false);
      expect(result.error).toContain('Failed to parse');
      expect(result.data).toBeUndefined();
    });

    it('should return success false for data missing required properties', () => {
      mockElement.textContent = JSON.stringify({ someProperty: 'value' });
      mockDocument.getElementById.mockReturnValue(mockElement);

      const result = WebviewInitializationDataExtractor.extract();

      expect(result.success).toBe(false);
      expect(result.error).toContain('missing required properties');
      expect(result.data).toBeUndefined();
    });

    it('should return success true for valid initialization data', () => {
      const validData: ThorgTabInitData = {
        timestamp: Date.now(),
        version: '1.0.0',
        noteId: 'test-note',
        serverBaseUrl: 'http://localhost:1111' as ServerBaseUrl,
      };

      mockElement.textContent = JSON.stringify(validData);
      mockDocument.getElementById.mockReturnValue(mockElement);

      const result = WebviewInitializationDataExtractor.extract<ThorgTabInitData>();

      expect(result.success).toBe(true);
      expect(result.data).toEqual(validData);
      expect(result.error).toBeUndefined();
    });
  });

  describe('extractOrThrow', () => {
    it('should throw error when element is not found', () => {
      mockDocument.getElementById.mockReturnValue(null);

      expect(() => WebviewInitializationDataExtractor.extractOrThrow()).toThrow(
        /Failed to extract required initialization data.*not found/
      );
    });

    it('should throw error when element is empty', () => {
      mockElement.textContent = '';
      mockDocument.getElementById.mockReturnValue(mockElement);

      expect(() => WebviewInitializationDataExtractor.extractOrThrow()).toThrow(
        /Failed to extract required initialization data.*empty/
      );
    });

    it('should throw error for invalid JSON', () => {
      mockElement.textContent = 'invalid json';
      mockDocument.getElementById.mockReturnValue(mockElement);

      expect(() => WebviewInitializationDataExtractor.extractOrThrow()).toThrow(
        /Failed to extract required initialization data.*Failed to parse/
      );
    });

    it('should throw error for data missing required properties', () => {
      mockElement.textContent = JSON.stringify({ someProperty: 'value' });
      mockDocument.getElementById.mockReturnValue(mockElement);

      expect(() => WebviewInitializationDataExtractor.extractOrThrow()).toThrow(
        /Failed to extract required initialization data.*missing required properties/
      );
    });

    it('should return data when extraction succeeds', () => {
      const validData: ThorgTabInitData = {
        timestamp: Date.now(),
        version: '1.0.0',
        noteId: 'test-note',
        serverBaseUrl: 'http://localhost:1111' as ServerBaseUrl,
      };

      mockElement.textContent = JSON.stringify(validData);
      mockDocument.getElementById.mockReturnValue(mockElement);

      const result = WebviewInitializationDataExtractor.extractOrThrow<ThorgTabInitData>();

      expect(result).toEqual(validData);
    });
  });

  describe('extractWithFallback', () => {
    it('should return fallback when extraction fails', () => {
      mockDocument.getElementById.mockReturnValue(null);

      const fallback: ThorgTabInitData = {
        timestamp: 0,
        version: '1.0.0',
        noteId: 'fallback-note',
        serverBaseUrl: 'http://localhost:1111' as ServerBaseUrl,
      };

      const result = WebviewInitializationDataExtractor.extractWithFallback(fallback);

      expect(result).toEqual(fallback);
    });

    it('should return extracted data when extraction succeeds', () => {
      const validData: ThorgTabInitData = {
        timestamp: Date.now(),
        version: '1.0.0',
        noteId: 'extracted-note',
        serverBaseUrl: 'http://localhost:1111' as ServerBaseUrl,
      };

      mockElement.textContent = JSON.stringify(validData);
      mockDocument.getElementById.mockReturnValue(mockElement);

      const fallback: ThorgTabInitData = {
        timestamp: 0,
        version: '1.0.0',
        noteId: 'fallback-note',
        serverBaseUrl: 'http://localhost:1111' as ServerBaseUrl,
      };

      const result = WebviewInitializationDataExtractor.extractWithFallback(fallback);

      expect(result).toEqual(validData);
    });
  });

  describe('hasInitializationData', () => {
    it('should return false when element does not exist', () => {
      mockDocument.getElementById.mockReturnValue(null);

      const result = WebviewInitializationDataExtractor.hasInitializationData();

      expect(result).toBe(false);
    });

    it('should return false when element is empty', () => {
      mockElement.textContent = '';
      mockDocument.getElementById.mockReturnValue(mockElement);

      const result = WebviewInitializationDataExtractor.hasInitializationData();

      expect(result).toBe(false);
    });

    it('should return true when element has content', () => {
      mockElement.textContent = '{"some": "data"}';
      mockDocument.getElementById.mockReturnValue(mockElement);

      const result = WebviewInitializationDataExtractor.hasInitializationData();

      expect(result).toBe(true);
    });
  });
});
