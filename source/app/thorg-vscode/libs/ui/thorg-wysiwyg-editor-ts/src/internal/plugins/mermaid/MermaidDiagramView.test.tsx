/**
 * @vitest-environment node
 *
 * Unit tests for exported pure functions from MermaidDiagramView.
 *
 * Tests focus on boundary detection utilities used for keyboard navigation:
 * - isOnFirstLine: Detects if cursor is on the first line of text
 * - isOnLastLine: Detects if cursor is on the last line of text
 * - shouldExitOnArrowKey: Determines when arrow keys should exit the edit area
 *
 * Component behavior (UI interactions, state management) is tested
 * via Playwright E2E tests in e2e/mermaid-interactions.spec.ts
 */

import { describe, it, expect } from 'vitest';
import { isOnFirstLine, isOnLastLine, shouldExitOnArrowKey } from './mermaidTextareaUtils';

// ============================================================================
// Textarea Boundary Detection Tests
// ============================================================================

describe('isOnFirstLine', () => {
  describe('GIVEN single-line content', () => {
    const value = 'graph TD';

    it('WHEN cursor at start THEN returns true', () => {
      expect(isOnFirstLine(value, 0)).toBe(true);
    });

    it('WHEN cursor at end THEN returns true', () => {
      expect(isOnFirstLine(value, value.length)).toBe(true);
    });

    it('WHEN cursor in middle THEN returns true', () => {
      expect(isOnFirstLine(value, 3)).toBe(true);
    });
  });

  describe('GIVEN multi-line content', () => {
    const value = 'line1\nline2\nline3';
    //             01234 5 67890 1 ...
    //             first   second  third

    it('WHEN cursor on first line THEN returns true', () => {
      expect(isOnFirstLine(value, 0)).toBe(true);
      expect(isOnFirstLine(value, 3)).toBe(true);
      expect(isOnFirstLine(value, 5)).toBe(true); // just before \n
    });

    it('WHEN cursor on second line THEN returns false', () => {
      expect(isOnFirstLine(value, 6)).toBe(false);
    });

    it('WHEN cursor on third line THEN returns false', () => {
      expect(isOnFirstLine(value, 12)).toBe(false);
    });
  });

  describe('GIVEN empty content', () => {
    it('WHEN cursor at 0 THEN returns true', () => {
      expect(isOnFirstLine('', 0)).toBe(true);
    });
  });
});

describe('isOnLastLine', () => {
  describe('GIVEN single-line content', () => {
    const value = 'graph TD';

    it('WHEN cursor at start THEN returns true', () => {
      expect(isOnLastLine(value, 0)).toBe(true);
    });

    it('WHEN cursor at end THEN returns true', () => {
      expect(isOnLastLine(value, value.length)).toBe(true);
    });

    it('WHEN cursor in middle THEN returns true', () => {
      expect(isOnLastLine(value, 3)).toBe(true);
    });
  });

  describe('GIVEN multi-line content', () => {
    const value = 'line1\nline2\nline3';

    it('WHEN cursor on last line THEN returns true', () => {
      expect(isOnLastLine(value, 12)).toBe(true);
      expect(isOnLastLine(value, value.length)).toBe(true);
    });

    it('WHEN cursor on first line THEN returns false', () => {
      expect(isOnLastLine(value, 0)).toBe(false);
      expect(isOnLastLine(value, 3)).toBe(false);
    });

    it('WHEN cursor on second line THEN returns false', () => {
      expect(isOnLastLine(value, 6)).toBe(false);
    });
  });

  describe('GIVEN empty content', () => {
    it('WHEN cursor at 0 THEN returns true', () => {
      expect(isOnLastLine('', 0)).toBe(true);
    });
  });

  describe('GIVEN content with trailing newline', () => {
    const value = 'line1\nline2\n';

    it('WHEN cursor on line2 before trailing newline THEN returns false', () => {
      // Known limitation (MC-3): cursor at end of line2 sees the trailing \n
      expect(isOnLastLine(value, 6)).toBe(false);
    });

    it('WHEN cursor after trailing newline THEN returns true', () => {
      expect(isOnLastLine(value, value.length)).toBe(true);
    });
  });
});

// ============================================================================
// Exit Navigation Decision Logic Tests
// ============================================================================

describe('shouldExitOnArrowKey', () => {
  const NO_MODIFIERS = { shiftKey: false, ctrlKey: false, metaKey: false, altKey: false };
  const multiLineValue = 'line1\nline2\nline3';

  describe('GIVEN ArrowUp key', () => {
    it('WHEN on first line without modifiers THEN returns above', () => {
      expect(shouldExitOnArrowKey('ArrowUp', NO_MODIFIERS, multiLineValue, 3)).toBe('above');
    });

    it('WHEN NOT on first line THEN returns null', () => {
      expect(shouldExitOnArrowKey('ArrowUp', NO_MODIFIERS, multiLineValue, 8)).toBeNull();
    });

    it('WHEN on first line with shift modifier THEN returns null', () => {
      expect(shouldExitOnArrowKey('ArrowUp', { ...NO_MODIFIERS, shiftKey: true }, multiLineValue, 3)).toBeNull();
    });

    it('WHEN on first line with ctrl modifier THEN returns null', () => {
      expect(shouldExitOnArrowKey('ArrowUp', { ...NO_MODIFIERS, ctrlKey: true }, multiLineValue, 3)).toBeNull();
    });

    it('WHEN on first line with meta modifier THEN returns null', () => {
      expect(shouldExitOnArrowKey('ArrowUp', { ...NO_MODIFIERS, metaKey: true }, multiLineValue, 3)).toBeNull();
    });

    it('WHEN on first line with alt modifier THEN returns null', () => {
      expect(shouldExitOnArrowKey('ArrowUp', { ...NO_MODIFIERS, altKey: true }, multiLineValue, 3)).toBeNull();
    });
  });

  describe('GIVEN ArrowDown key', () => {
    it('WHEN on last line without modifiers THEN returns below', () => {
      expect(shouldExitOnArrowKey('ArrowDown', NO_MODIFIERS, multiLineValue, 14)).toBe('below');
    });

    it('WHEN NOT on last line THEN returns null', () => {
      expect(shouldExitOnArrowKey('ArrowDown', NO_MODIFIERS, multiLineValue, 3)).toBeNull();
    });

    it('WHEN on last line with shift modifier THEN returns null', () => {
      expect(shouldExitOnArrowKey('ArrowDown', { ...NO_MODIFIERS, shiftKey: true }, multiLineValue, 14)).toBeNull();
    });
  });

  describe('GIVEN non-arrow keys', () => {
    it('WHEN Enter key THEN returns null', () => {
      expect(shouldExitOnArrowKey('Enter', NO_MODIFIERS, multiLineValue, 0)).toBeNull();
    });

    it('WHEN Escape key THEN returns null', () => {
      expect(shouldExitOnArrowKey('Escape', NO_MODIFIERS, multiLineValue, 0)).toBeNull();
    });

    it('WHEN letter key THEN returns null', () => {
      expect(shouldExitOnArrowKey('a', NO_MODIFIERS, multiLineValue, 0)).toBeNull();
    });
  });

  describe('GIVEN single-line content', () => {
    const singleLine = 'graph TD';

    it('WHEN ArrowUp THEN returns above', () => {
      expect(shouldExitOnArrowKey('ArrowUp', NO_MODIFIERS, singleLine, 3)).toBe('above');
    });

    it('WHEN ArrowDown THEN returns below', () => {
      expect(shouldExitOnArrowKey('ArrowDown', NO_MODIFIERS, singleLine, 3)).toBe('below');
    });
  });

  describe('GIVEN empty content', () => {
    it('WHEN ArrowUp THEN returns above', () => {
      expect(shouldExitOnArrowKey('ArrowUp', NO_MODIFIERS, '', 0)).toBe('above');
    });

    it('WHEN ArrowDown THEN returns below', () => {
      expect(shouldExitOnArrowKey('ArrowDown', NO_MODIFIERS, '', 0)).toBe('below');
    });
  });
});
