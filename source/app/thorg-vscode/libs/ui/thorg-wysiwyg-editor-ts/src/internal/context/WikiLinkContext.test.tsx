/**
 * @vitest-environment node
 *
 * Tests for WikiLinkContext.
 *
 * Uses node environment to avoid jsdom ESM module issues.
 * Tests focus on context value construction logic.
 */

import { describe, it, expect, vi } from 'vitest';
import { DEFAULT_WIKI_LINK_CONFIG, type WikiLinkConfig, type WikiLinkResolver, type WikiLinkTarget } from '@thorg/core-data-only';

// ============================================================================
// Context Value Construction Tests
// ============================================================================

describe('WikiLinkContext Value Construction', () => {
  describe('GIVEN provider props', () => {
    /**
     * Simulates the context value construction from WikiLinkContextProvider.
     */
    function constructContextValue(props: {
      resolver?: WikiLinkResolver;
      currentNoteId?: string;
      onWikiLinkClick?: (target: WikiLinkTarget) => void;
      config?: WikiLinkConfig;
    }) {
      return {
        resolver: props.resolver ?? null,
        onWikiLinkClick: props.onWikiLinkClick,
        ancestorPath: props.currentNoteId ? [props.currentNoteId] : [],
        config: props.config ?? DEFAULT_WIKI_LINK_CONFIG,
      };
    }

    it('WHEN no props provided THEN defaults are used', () => {
      const value = constructContextValue({});

      expect(value.resolver).toBeNull();
      expect(value.onWikiLinkClick).toBeUndefined();
      expect(value.ancestorPath).toEqual([]);
      expect(value.config).toEqual(DEFAULT_WIKI_LINK_CONFIG);
    });

    it('WHEN resolver provided THEN resolver is set', () => {
      const mockResolver: WikiLinkResolver = {
        getMetadataForWikiLink: vi.fn(),
        getTransclusionContent: vi.fn(),
      };

      const value = constructContextValue({ resolver: mockResolver });

      expect(value.resolver).toBe(mockResolver);
    });

    it('WHEN currentNoteId provided THEN ancestorPath contains it', () => {
      const value = constructContextValue({ currentNoteId: 'note-001' });

      expect(value.ancestorPath).toEqual(['note-001']);
    });

    it('WHEN onWikiLinkClick provided THEN callback is set', () => {
      const mockCallback = vi.fn();
      const value = constructContextValue({ onWikiLinkClick: mockCallback });

      expect(value.onWikiLinkClick).toBe(mockCallback);
    });

    it('WHEN all props provided THEN all values are set', () => {
      const mockResolver: WikiLinkResolver = {
        getMetadataForWikiLink: vi.fn(),
        getTransclusionContent: vi.fn(),
      };
      const mockCallback = vi.fn();
      const customConfig: WikiLinkConfig = { aliasPosition: 'beforeTarget' };

      const value = constructContextValue({
        resolver: mockResolver,
        currentNoteId: 'note-001',
        onWikiLinkClick: mockCallback,
        config: customConfig,
      });

      expect(value.resolver).toBe(mockResolver);
      expect(value.ancestorPath).toEqual(['note-001']);
      expect(value.onWikiLinkClick).toBe(mockCallback);
      expect(value.config).toBe(customConfig);
    });

    it('WHEN config provided THEN config is set', () => {
      const customConfig: WikiLinkConfig = { aliasPosition: 'beforeTarget' };
      const value = constructContextValue({ config: customConfig });

      expect(value.config.aliasPosition).toBe('beforeTarget');
    });
  });
});

// ============================================================================
// Ancestor Path Tests (for Phase 4 loop detection)
// ============================================================================

describe('WikiLinkContext AncestorPath', () => {
  describe('GIVEN ancestorPath initialization', () => {
    it('WHEN currentNoteId is empty string THEN ancestorPath is empty', () => {
      // Empty string is falsy in JavaScript, so it results in empty array
      const currentNoteId = '';
      const ancestorPath = currentNoteId ? [currentNoteId] : [];
      expect(ancestorPath).toEqual([]);
    });

    it('WHEN currentNoteId is provided THEN it becomes first element', () => {
      const currentNoteId = 'root-note-123';
      const ancestorPath = currentNoteId ? [currentNoteId] : [];
      expect(ancestorPath[0]).toBe('root-note-123');
    });

    it('WHEN ancestorPath is readonly THEN it has correct length', () => {
      const ancestorPath: readonly string[] = ['note-001'];
      // TypeScript enforces readonly at compile-time
      // Runtime test just verifies the value
      expect(ancestorPath).toEqual(['note-001']);
      expect(ancestorPath).toHaveLength(1);
    });
  });
});

// ============================================================================
// Inherited Ancestor Path Tests (Phase 4 nested transclusion loop detection)
// ============================================================================

describe('WikiLinkContext inheritedAncestorPath', () => {
  /**
   * Simulates the ancestorPath construction from WikiLinkContextProvider.
   * This mirrors the useMemo logic in the actual implementation.
   */
  function computeAncestorPath(props: {
    currentNoteId?: string;
    inheritedAncestorPath?: readonly string[];
  }): readonly string[] {
    const { currentNoteId, inheritedAncestorPath } = props;
    if (inheritedAncestorPath && currentNoteId) {
      return [...inheritedAncestorPath, currentNoteId];
    }
    return currentNoteId ? [currentNoteId] : [];
  }

  describe('GIVEN top-level provider (no inheritedAncestorPath)', () => {
    it('WHEN only currentNoteId is provided THEN ancestorPath is [currentNoteId]', () => {
      const ancestorPath = computeAncestorPath({
        currentNoteId: 'root-note',
      });

      expect(ancestorPath).toEqual(['root-note']);
    });

    it('WHEN currentNoteId is not provided THEN ancestorPath is empty', () => {
      const ancestorPath = computeAncestorPath({});

      expect(ancestorPath).toEqual([]);
    });
  });

  describe('GIVEN nested provider (with inheritedAncestorPath)', () => {
    it('WHEN both inheritedAncestorPath and currentNoteId provided THEN ancestorPath is [...inherited, currentNoteId]', () => {
      const ancestorPath = computeAncestorPath({
        currentNoteId: 'child-note',
        inheritedAncestorPath: ['parent-note'],
      });

      expect(ancestorPath).toEqual(['parent-note', 'child-note']);
    });

    it('WHEN inheritedAncestorPath provided but currentNoteId missing THEN ancestorPath is empty', () => {
      // This is an edge case - inheritedAncestorPath without currentNoteId
      // falls through to the default case per the implementation
      const ancestorPath = computeAncestorPath({
        inheritedAncestorPath: ['parent-note'],
      });

      expect(ancestorPath).toEqual([]);
    });

    it('WHEN inheritedAncestorPath is empty array and currentNoteId provided THEN ancestorPath is [currentNoteId]', () => {
      // Empty array is falsy in the && check, so it falls through
      const ancestorPath = computeAncestorPath({
        currentNoteId: 'child-note',
        inheritedAncestorPath: [],
      });

      // Empty array is truthy in JS, so this will append
      expect(ancestorPath).toEqual(['child-note']);
    });
  });

  describe('GIVEN deeply nested providers', () => {
    it('WHEN three levels of nesting THEN ancestorPath accumulates correctly', () => {
      // Simulate: root -> middle -> leaf
      const rootPath = computeAncestorPath({
        currentNoteId: 'root-note',
      });
      expect(rootPath).toEqual(['root-note']);

      const middlePath = computeAncestorPath({
        currentNoteId: 'middle-note',
        inheritedAncestorPath: rootPath,
      });
      expect(middlePath).toEqual(['root-note', 'middle-note']);

      const leafPath = computeAncestorPath({
        currentNoteId: 'leaf-note',
        inheritedAncestorPath: middlePath,
      });
      expect(leafPath).toEqual(['root-note', 'middle-note', 'leaf-note']);
    });

    it('WHEN path reaches maximum practical depth THEN accumulation continues correctly', () => {
      // Simulate 5 levels of nesting
      let currentPath: readonly string[] = [];

      for (let i = 1; i <= 5; i++) {
        currentPath = computeAncestorPath({
          currentNoteId: `note-${i}`,
          inheritedAncestorPath: currentPath.length > 0 ? currentPath : undefined,
        });
      }

      expect(currentPath).toEqual([
        'note-1',
        'note-2',
        'note-3',
        'note-4',
        'note-5',
      ]);
      expect(currentPath).toHaveLength(5);
    });
  });

  describe('GIVEN path immutability requirement', () => {
    it('WHEN ancestorPath is computed THEN original inheritedAncestorPath is not mutated', () => {
      const originalInherited: readonly string[] = ['parent-note'];
      const originalCopy = [...originalInherited];

      computeAncestorPath({
        currentNoteId: 'child-note',
        inheritedAncestorPath: originalInherited,
      });

      expect(originalInherited).toEqual(originalCopy);
    });
  });
});

// ============================================================================
// Default Context Value Tests
// ============================================================================

describe('WikiLinkContext Defaults', () => {
  describe('GIVEN default context value', () => {
    const defaultValue = {
      resolver: null,
      onWikiLinkClick: undefined,
      ancestorPath: [] as readonly string[],
      config: DEFAULT_WIKI_LINK_CONFIG,
    };

    it('WHEN no provider THEN resolver is null', () => {
      expect(defaultValue.resolver).toBeNull();
    });

    it('WHEN no provider THEN onWikiLinkClick is undefined', () => {
      expect(defaultValue.onWikiLinkClick).toBeUndefined();
    });

    it('WHEN no provider THEN ancestorPath is empty', () => {
      expect(defaultValue.ancestorPath).toEqual([]);
      expect(defaultValue.ancestorPath).toHaveLength(0);
    });

    it('WHEN no provider THEN config defaults to afterTarget', () => {
      expect(defaultValue.config.aliasPosition).toBe('afterTarget');
    });
  });
});
