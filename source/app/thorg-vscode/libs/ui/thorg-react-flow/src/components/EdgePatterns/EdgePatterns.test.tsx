import { describe, it, expect } from 'vitest';
import { EdgePatterns } from './EdgePatterns';
import { EmbedHierarchyPattern } from './EmbedHierarchyPattern';
import { mockLightTheme } from 'thorg_thorg-ui-test-tools';

describe('EdgePatterns', () => {
  it('should be a function component', () => {
    expect(typeof EdgePatterns).toBe('function');
  });

  it('should accept theme props', () => {
    expect(() => EdgePatterns({ theme: mockLightTheme })).not.toThrow();
  });
});

describe('EmbedHierarchyPattern', () => {
  it('should be a function component', () => {
    expect(typeof EmbedHierarchyPattern).toBe('function');
  });

  it('should accept theme props', () => {
    expect(() => EmbedHierarchyPattern({ theme: mockLightTheme })).not.toThrow();
  });
});
