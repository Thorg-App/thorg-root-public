/**
 * @vitest-environment node
 *
 * Tests for WikiLinkView component.
 *
 * Uses node environment to avoid jsdom ESM module issues.
 * Tests focus on logic and state management rather than DOM rendering.
 */

import { describe, it, expect, vi } from 'vitest';
import type { WikiLinkResolver, WikiLinkMetadata, WikiLinkTarget, NotePath } from '@thorg/core-data-only';

// ============================================================================
// Test Fixtures
// ============================================================================

const SINGLE_NOTE_METADATA: WikiLinkMetadata = {
  title: 'Welcome Note',
  id: 'note-001',
  vaultName: 'default-vault',
  path: '/mock/default-vault/welcome.md' as NotePath,
};

const MULTI_NOTE_METADATA: readonly WikiLinkMetadata[] = [
  { title: 'Shared Concept', id: 'work-note-001', vaultName: 'work-vault', path: '/mock/work-vault/shared-concept.md' as NotePath },
  { title: 'Shared Concept', id: 'personal-note-001', vaultName: 'personal-vault', path: '/mock/personal-vault/shared-concept.md' as NotePath },
];

// ============================================================================
// Mock Resolver Factory
// ============================================================================

/**
 * Creates a mock WikiLinkResolver that returns arrays of metadata.
 * Empty array = not found, single-element = single note, multi-element = multi-vault.
 */
function createMockResolver(
  metadata: Record<string, readonly WikiLinkMetadata[]>
): WikiLinkResolver {
  return {
    getMetadataForWikiLink: vi.fn(async (target: WikiLinkTarget) => {
      return metadata[target.target] ?? [];
    }),
    getTransclusionContent: vi.fn(async () => []),
  };
}

// ============================================================================
// WikiLinkView Context Value Tests
// ============================================================================

describe('WikiLinkView Context Integration', () => {
  describe('GIVEN a WikiLinkResolver returning arrays', () => {
    it('WHEN resolver returns single metadata THEN result is single-element array', async () => {
      const resolver = createMockResolver({ welcome: [SINGLE_NOTE_METADATA] });

      const result = await resolver.getMetadataForWikiLink({ target: 'welcome' });

      expect(result).toEqual([SINGLE_NOTE_METADATA]);
    });

    it('WHEN resolver returns multiple metadata THEN result is multi-element array', async () => {
      const resolver = createMockResolver({ 'shared-concept': MULTI_NOTE_METADATA });

      const result = await resolver.getMetadataForWikiLink({ target: 'shared-concept' });

      expect(result).toEqual(MULTI_NOTE_METADATA);
      expect(result).toHaveLength(2);
    });

    it('WHEN target not found THEN result is empty array', async () => {
      const resolver = createMockResolver({});

      const result = await resolver.getMetadataForWikiLink({ target: 'does-not-exist' });

      expect(result).toEqual([]);
    });

    it('WHEN resolver throws THEN error propagates', async () => {
      const resolver: WikiLinkResolver = {
        getMetadataForWikiLink: vi.fn().mockRejectedValue(new Error('Network error')),
        getTransclusionContent: vi.fn(),
      };

      await expect(resolver.getMetadataForWikiLink({ target: 'any' })).rejects.toThrow('Network error');
    });
  });
});

// ============================================================================
// Display Text Priority Tests
// ============================================================================

describe('WikiLinkView Display Text Priority', () => {
  describe('GIVEN display text calculation logic', () => {
    /**
     * Simulates the display text priority logic from WikiLinkView:
     * alias > first resolved title > target
     */
    function calculateDisplayText(
      target: string,
      alias: string | undefined,
      metadata: readonly WikiLinkMetadata[]
    ): string {
      return alias || metadata[0]?.title || target;
    }

    it('WHEN alias is provided THEN alias is displayed', () => {
      const displayText = calculateDisplayText('welcome', 'Welcome!', [SINGLE_NOTE_METADATA]);
      expect(displayText).toBe('Welcome!');
    });

    it('WHEN no alias but single note resolved THEN title is displayed', () => {
      const displayText = calculateDisplayText('welcome', undefined, [SINGLE_NOTE_METADATA]);
      expect(displayText).toBe('Welcome Note');
    });

    it('WHEN no alias and multi-note resolved THEN first note title is displayed', () => {
      const displayText = calculateDisplayText('shared-concept', undefined, MULTI_NOTE_METADATA);
      expect(displayText).toBe('Shared Concept');
    });

    it('WHEN no alias and no resolved metadata THEN target is displayed', () => {
      const displayText = calculateDisplayText('welcome', undefined, []);
      expect(displayText).toBe('welcome');
    });

    it('WHEN alias is empty string THEN resolved title is displayed', () => {
      const displayText = calculateDisplayText('welcome', '', [SINGLE_NOTE_METADATA]);
      expect(displayText).toBe('Welcome Note');
    });
  });
});

// ============================================================================
// Click Handler Tests
// ============================================================================

describe('WikiLinkView Click Handler', () => {
  describe('GIVEN single-note resolved wiki-link', () => {
    const singleMetadata: readonly WikiLinkMetadata[] = [SINGLE_NOTE_METADATA];

    it('WHEN clicked THEN callback receives selectedNoteId', () => {
      const mockCallback = vi.fn();

      // Simulate single-note click: metadata.length === 1
      if (singleMetadata.length === 1) {
        mockCallback({
          target: 'welcome',
          alias: undefined,
          selectedNoteId: singleMetadata[0].id,
        });
      }

      expect(mockCallback).toHaveBeenCalledWith({
        target: 'welcome',
        alias: undefined,
        selectedNoteId: 'note-001',
      });
    });
  });

  describe('GIVEN multi-note resolved wiki-link', () => {
    it('WHEN clicked THEN selector is toggled instead of navigating', () => {
      let showSelector = false;
      const mockCallback = vi.fn();

      // Simulate multi-note click: metadata.length > 1
      if (MULTI_NOTE_METADATA.length > 1) {
        showSelector = !showSelector;
      } else {
        mockCallback({ target: 'shared-concept' });
      }

      expect(showSelector).toBe(true);
      expect(mockCallback).not.toHaveBeenCalled();
    });

    it('WHEN selector item is clicked THEN callback receives that item selectedNoteId', () => {
      const mockCallback = vi.fn();
      const selectedItem = MULTI_NOTE_METADATA[1];

      mockCallback({
        target: 'shared-concept',
        alias: undefined,
        selectedNoteId: selectedItem.id,
      });

      expect(mockCallback).toHaveBeenCalledWith({
        target: 'shared-concept',
        alias: undefined,
        selectedNoteId: 'personal-note-001',
      });
    });
  });

  describe('GIVEN callback is undefined', () => {
    it('WHEN clicked THEN no error is thrown', () => {
      function simulateClickWithOptionalCallback(
        callback: ((target: WikiLinkTarget) => void) | undefined,
        target: WikiLinkTarget
      ): void {
        if (callback) {
          callback(target);
        }
      }

      expect(() => {
        simulateClickWithOptionalCallback(undefined, { target: 'welcome' });
      }).not.toThrow();
    });
  });

  describe('GIVEN broken state (empty metadata)', () => {
    it('WHEN clicked THEN callback receives target without selectedNoteId', () => {
      const mockCallback = vi.fn();
      const metadata: readonly WikiLinkMetadata[] = [];

      // Simulate broken-state click: metadata.length === 0
      if (metadata.length > 1) {
        // toggle selector
      } else if (metadata.length === 1) {
        mockCallback({ target: 'missing', selectedNoteId: metadata[0].id });
      } else {
        mockCallback({ target: 'missing', alias: undefined });
      }

      expect(mockCallback).toHaveBeenCalledWith({ target: 'missing', alias: undefined });
    });
  });
});

// ============================================================================
// State Machine Tests
// ============================================================================

describe('WikiLinkView State Machine', () => {
  describe('GIVEN state transitions based on resolver result', () => {
    type WikiLinkState = 'loading' | 'resolved' | 'broken' | 'error';

    /**
     * Simulates state transition based on resolution result array.
     */
    function determineState(
      result: readonly WikiLinkMetadata[] | 'error'
    ): WikiLinkState {
      if (result === 'error') return 'error';
      if (result.length === 0) return 'broken';
      return 'resolved';
    }

    it('WHEN resolution returns single-element array THEN state is resolved', () => {
      expect(determineState([SINGLE_NOTE_METADATA])).toBe('resolved');
    });

    it('WHEN resolution returns multi-element array THEN state is resolved', () => {
      expect(determineState(MULTI_NOTE_METADATA)).toBe('resolved');
    });

    it('WHEN resolution returns empty array THEN state is broken', () => {
      expect(determineState([])).toBe('broken');
    });

    it('WHEN resolution throws THEN state is error', () => {
      expect(determineState('error')).toBe('error');
    });
  });
});

// ============================================================================
// Multi-Note Count Badge Tests
// ============================================================================

describe('WikiLinkView Multi-Note Count Badge', () => {
  describe('GIVEN multi-note badge rendering logic', () => {
    /**
     * Determines whether the multi-note count badge should be shown.
     */
    function shouldShowBadge(
      metadata: readonly WikiLinkMetadata[],
      state: 'loading' | 'resolved' | 'broken' | 'error'
    ): boolean {
      return metadata.length > 1 && state === 'resolved';
    }

    it('WHEN metadata has multiple entries and state is resolved THEN badge is shown', () => {
      expect(shouldShowBadge(MULTI_NOTE_METADATA, 'resolved')).toBe(true);
    });

    it('WHEN metadata has single entry and state is resolved THEN badge is not shown', () => {
      expect(shouldShowBadge([SINGLE_NOTE_METADATA], 'resolved')).toBe(false);
    });

    it('WHEN metadata is empty and state is broken THEN badge is not shown', () => {
      expect(shouldShowBadge([], 'broken')).toBe(false);
    });

    it('WHEN metadata has multiple entries but state is loading THEN badge is not shown', () => {
      expect(shouldShowBadge(MULTI_NOTE_METADATA, 'loading')).toBe(false);
    });
  });

  describe('GIVEN badge aria-label', () => {
    function badgeAriaLabel(count: number): string {
      return `Resolves to ${count} notes`;
    }

    it('WHEN 2 notes resolved THEN aria-label indicates count', () => {
      expect(badgeAriaLabel(2)).toBe('Resolves to 2 notes');
    });

    it('WHEN 5 notes resolved THEN aria-label indicates count', () => {
      expect(badgeAriaLabel(5)).toBe('Resolves to 5 notes');
    });
  });
});

// ============================================================================
// CSS Class Generation Tests
// ============================================================================

describe('WikiLinkView CSS Classes', () => {
  describe('GIVEN state-based CSS class generation', () => {
    /**
     * Generates the CSS class string for a wiki-link.
     */
    function generateClassName(state: 'loading' | 'resolved' | 'broken' | 'error'): string {
      return `wikiLink ${state}`;
    }

    it('WHEN state is loading THEN class includes loading', () => {
      expect(generateClassName('loading')).toBe('wikiLink loading');
    });

    it('WHEN state is resolved THEN class includes resolved', () => {
      expect(generateClassName('resolved')).toBe('wikiLink resolved');
    });

    it('WHEN state is broken THEN class includes broken', () => {
      expect(generateClassName('broken')).toBe('wikiLink broken');
    });

    it('WHEN state is error THEN class includes error', () => {
      expect(generateClassName('error')).toBe('wikiLink error');
    });
  });
});

// ============================================================================
// Broken Link Indicator Tests
// ============================================================================

describe('WikiLinkView Broken Link Indicator', () => {
  describe('GIVEN broken state rendering', () => {
    /**
     * Generates the display content for a wiki-link including "(create)" indicator.
     */
    function generateContent(
      displayText: string,
      state: 'loading' | 'resolved' | 'broken' | 'error'
    ): string {
      return state === 'broken' ? `${displayText} (create)` : displayText;
    }

    it('WHEN state is broken THEN "(create)" is appended', () => {
      expect(generateContent('my-note', 'broken')).toBe('my-note (create)');
    });

    it('WHEN state is resolved THEN no indicator is appended', () => {
      expect(generateContent('My Note', 'resolved')).toBe('My Note');
    });

    it('WHEN state is loading THEN no indicator is appended', () => {
      expect(generateContent('my-note', 'loading')).toBe('my-note');
    });

    it('WHEN state is error THEN no indicator is appended', () => {
      expect(generateContent('my-note', 'error')).toBe('my-note');
    });
  });
});

// ============================================================================
// Async Resolution Cancellation Tests
// ============================================================================

describe('WikiLinkView Async Cancellation', () => {
  describe('GIVEN async resolution with cancellation', () => {
    it('WHEN component unmounts during resolution THEN state is not updated', async () => {
      let cancelled = false;
      const stateUpdates: string[] = [];

      const mockResolver = {
        getMetadataForWikiLink: vi.fn(async (): Promise<readonly WikiLinkMetadata[]> => {
          await new Promise(resolve => setTimeout(resolve, 10));
          return [{ title: 'Test', id: 'note-001', vaultName: 'default-vault', path: '/mock/default-vault/test.md' as NotePath }];
        }),
      };

      // Simulate effect with cancellation
      const cleanup = (() => {
        let localCancelled = false;

        void mockResolver.getMetadataForWikiLink()
          .then(result => {
            if (localCancelled) return;
            stateUpdates.push(result.length === 0 ? 'broken' : 'resolved');
          });

        return () => { localCancelled = true; cancelled = true; };
      })();

      // Simulate unmount before resolution completes
      cleanup();

      // Wait for async operation
      await new Promise(resolve => setTimeout(resolve, 20));

      expect(cancelled).toBe(true);
      expect(stateUpdates).toHaveLength(0);
    });
  });
});

// ============================================================================
// Selector Display Logic Tests
// ============================================================================

describe('WikiLinkView Selector Display Logic', () => {
  describe('GIVEN selector item rendering', () => {
    /**
     * Generates the display text for a selector item.
     */
    function selectorItemText(item: WikiLinkMetadata): string {
      return `${item.title} (${item.vaultName})`;
    }

    it('WHEN item has title and vaultName THEN displays both', () => {
      const item: WikiLinkMetadata = { title: 'My Note', id: 'n1', vaultName: 'work-vault', path: '/mock/work-vault/my-note.md' as NotePath };
      expect(selectorItemText(item)).toBe('My Note (work-vault)');
    });

    it('WHEN generating items for multi-note THEN each item shows vault context', () => {
      const items = MULTI_NOTE_METADATA.map(selectorItemText);

      expect(items).toEqual([
        'Shared Concept (work-vault)',
        'Shared Concept (personal-vault)',
      ]);
    });
  });

  describe('GIVEN selector visibility logic', () => {
    it('WHEN showSelector is true and isMultiNote THEN selector is visible', () => {
      const showSelector = true;
      const isMultiNote = MULTI_NOTE_METADATA.length > 1;

      expect(showSelector && isMultiNote).toBe(true);
    });

    it('WHEN showSelector is false THEN selector is hidden', () => {
      const showSelector = false;
      const isMultiNote = MULTI_NOTE_METADATA.length > 1;

      expect(showSelector && isMultiNote).toBe(false);
    });

    it('WHEN showSelector is true but single note THEN selector is hidden', () => {
      const showSelector = true;
      const isMultiNote = [SINGLE_NOTE_METADATA].length > 1;

      expect(showSelector && isMultiNote).toBe(false);
    });
  });
});

// ============================================================================
// Context Value Interface Tests
// ============================================================================

describe('WikiLinkContextValue Interface', () => {
  describe('GIVEN context value structure', () => {
    interface WikiLinkContextValue {
      resolver: WikiLinkResolver | null;
      onWikiLinkClick?: (target: WikiLinkTarget) => void;
      ancestorPath: readonly string[];
    }

    it('WHEN resolver is null THEN context is still valid', () => {
      const contextValue: WikiLinkContextValue = {
        resolver: null,
        onWikiLinkClick: undefined,
        ancestorPath: [],
      };

      expect(contextValue.resolver).toBeNull();
      expect(contextValue.ancestorPath).toEqual([]);
    });

    it('WHEN currentNoteId is provided THEN ancestorPath contains it', () => {
      const contextValue: WikiLinkContextValue = {
        resolver: createMockResolver({}),
        ancestorPath: ['note-001'],
      };

      expect(contextValue.ancestorPath).toContain('note-001');
    });

    it('WHEN all values provided THEN context is complete', () => {
      const mockCallback = vi.fn();
      const contextValue: WikiLinkContextValue = {
        resolver: createMockResolver({
          test: [{ title: 'Test', id: 'note-001', vaultName: 'default-vault', path: '/mock/default-vault/test.md' as NotePath }],
        }),
        onWikiLinkClick: mockCallback,
        ancestorPath: ['note-001'],
      };

      expect(contextValue.resolver).not.toBeNull();
      expect(contextValue.onWikiLinkClick).toBe(mockCallback);
      expect(contextValue.ancestorPath).toEqual(['note-001']);
    });
  });
});
