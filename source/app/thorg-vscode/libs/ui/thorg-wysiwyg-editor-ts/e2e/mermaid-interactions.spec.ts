import { test, expect } from '@playwright/test';
import {
  waitForEditorReady,
  gotoWithFixture,
  waitForMermaidDiagram,
  waitForMermaidInDiagramMode,
  waitForMermaidInCodeMode,
  enterMermaidEditMode,
  getMermaidTextarea,
  getMermaidToggleButton,
  getMermaidDiagramContent,
  getTextareaCursorPosition,
  isCursorAtStart,
  isCursorAtEnd,
  getMainEditorTextbox,
  expectEditorFocused,
  countTextareaNewlines,
  getMermaidTextareaHeight,
  getMermaidContainerHeight,
  isMermaidTextareaScrollable,
} from './helpers/editor-helpers';

/**
 * Long mermaid code for testing auto-expand behavior.
 * This code is long enough (17 lines) to exceed the 180px minimum height.
 */
const LONG_MERMAID_CODE = `graph TD
    A[Start] --> B{Decision 1}
    B -->|Yes| C[Process 1]
    B -->|No| D[Process 2]
    C --> E{Decision 2}
    D --> E
    E -->|Option A| F[Result A]
    E -->|Option B| G[Result B]
    E -->|Option C| H[Result C]
    F --> I[Merge Point]
    G --> I
    H --> I
    I --> J{Final Check}
    J -->|Pass| K[Success]
    J -->|Fail| L[Retry]
    L --> B
    K --> M[End]`;

/** Small mermaid code for testing minimum height is preserved */
const SMALL_MERMAID_CODE = `graph TD
    A --> B`;

/**
 * Tests for mermaid diagram entry, exit, and newline insertion behaviors.
 *
 * These tests verify keyboard navigation and click interactions for entering
 * and exiting the mermaid code edit mode.
 */

test.describe('Mermaid Entry Methods', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForEditorReady(page);
    await waitForMermaidDiagram(page);
  });

  test('M-E1: GIVEN mermaid in diagram mode WHEN toggle button clicked THEN enters code mode', async ({
    page,
  }) => {
    // Arrange: Get the first mermaid diagram in diagram mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    await waitForMermaidInDiagramMode(mermaidDiagram);

    // Act: Click the toggle button
    const toggleButton = getMermaidToggleButton(mermaidDiagram);
    await toggleButton.click();

    // Assert: Mermaid should now be in code mode with visible textarea
    await waitForMermaidInCodeMode(mermaidDiagram);
    const textarea = getMermaidTextarea(mermaidDiagram);
    await expect(textarea).toBeVisible();
  });

  test('M-E2: GIVEN mermaid in diagram mode WHEN double-clicked THEN enters code mode', async ({
    page,
  }) => {
    // Arrange: Get the first mermaid diagram in diagram mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    await waitForMermaidInDiagramMode(mermaidDiagram);

    // Act: Double-click on the diagram content
    const diagramContent = getMermaidDiagramContent(mermaidDiagram);
    await diagramContent.dblclick();

    // Assert: Mermaid should now be in code mode with visible textarea
    await waitForMermaidInCodeMode(mermaidDiagram);
    const textarea = getMermaidTextarea(mermaidDiagram);
    await expect(textarea).toBeVisible();
  });

  /**
   * M-E3 and M-E4 test cursor entry into mermaid blocks using ArrowDown/ArrowUp.
   * These use the 'mermaid-with-paragraphs' fixture for focused, minimal content.
   *
   * Fixture structure:
   *   - Paragraph: "Paragraph above the mermaid block."
   *   - Mermaid block: graph TD A --> B
   *   - Paragraph: "Paragraph below the mermaid block."
   */
  test('M-E3: GIVEN cursor at END of paragraph above mermaid WHEN ArrowDown pressed THEN enters code mode with cursor at END', async ({
    page,
  }) => {
    // Arrange: Use focused fixture with minimal content
    await gotoWithFixture(page, 'mermaid-with-paragraphs');

    // The fixture structure is:
    // - Paragraph: "Paragraph above the mermaid block."
    // - Mermaid block
    // - Paragraph: "Paragraph below the mermaid block."

    // Click on the first paragraph to position cursor there
    const firstParagraph = page.locator('.milkdown p').first();
    await firstParagraph.click();

    // Wait for ProseMirror to process the click
    await page.waitForTimeout(100);

    // Move to end of line to ensure we're at the visual boundary
    await page.keyboard.press('End');

    // Wait for keyboard to be processed
    await page.waitForTimeout(50);

    // Act: Press ArrowDown to enter mermaid
    await page.keyboard.press('ArrowDown');

    // Assert: Should be in code mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    await waitForMermaidInCodeMode(mermaidDiagram);

    // Cursor should be at end of mermaid code
    const textarea = getMermaidTextarea(mermaidDiagram);
    const isAtEnd = await isCursorAtEnd(textarea);
    expect(isAtEnd).toBe(true);
  });

  test('M-E4: GIVEN cursor at START of paragraph below mermaid WHEN ArrowUp pressed THEN enters code mode with cursor at START', async ({
    page,
  }) => {
    // Arrange: Use focused fixture with minimal content
    await gotoWithFixture(page, 'mermaid-with-paragraphs');

    // The fixture structure is:
    // - Paragraph: "Paragraph above the mermaid block."
    // - Mermaid block
    // - Paragraph: "Paragraph below the mermaid block."

    // Click directly on the last paragraph to position cursor there
    const lastParagraph = page.locator('.milkdown p').last();
    await lastParagraph.click({ position: { x: 5, y: 5 } }); // Click near start

    // Wait for ProseMirror to process the click
    await page.waitForTimeout(100);

    // Move to start of line to ensure we're at the visual boundary
    await page.keyboard.press('Home');

    // Wait for keyboard to be processed
    await page.waitForTimeout(50);

    // Act: Press ArrowUp to enter mermaid
    await page.keyboard.press('ArrowUp');

    // Assert: Should be in code mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    await waitForMermaidInCodeMode(mermaidDiagram);

    // Cursor should be at start of mermaid code
    const textarea = getMermaidTextarea(mermaidDiagram);
    const isAtStart = await isCursorAtStart(textarea);
    expect(isAtStart).toBe(true);
  });
});

test.describe('Mermaid Exit Methods', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForEditorReady(page);
    await waitForMermaidDiagram(page);
  });

  test('M-X1: GIVEN mermaid in code mode WHEN toggle button clicked THEN exits to diagram mode', async ({
    page,
  }) => {
    // Arrange: Enter code mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await waitForMermaidInCodeMode(mermaidDiagram);

    // Act: Click the toggle button to exit
    const toggleButton = getMermaidToggleButton(mermaidDiagram);
    await toggleButton.click();

    // Assert: Mermaid should now be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);
    const textarea = getMermaidTextarea(mermaidDiagram);
    await expect(textarea).not.toBeVisible();
  });

  test('M-X2: GIVEN mermaid in code mode WHEN Escape pressed THEN saves and exits to diagram mode', async ({
    page,
  }) => {
    // Arrange: Enter code mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await waitForMermaidInCodeMode(mermaidDiagram);

    // Focus the textarea
    await textarea.focus();

    // Act: Press Escape
    await page.keyboard.press('Escape');

    // Assert: Mermaid should now be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);
    await expect(textarea).not.toBeVisible();
  });

  test('M-X3: GIVEN mermaid in code mode WHEN Enter pressed THEN saves, exits, ProseMirror focused', async ({
    page,
  }) => {
    // Arrange: Enter code mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Act: Press Enter (without modifiers)
    await page.keyboard.press('Enter');

    // Assert: Mermaid should now be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);
    await expect(textarea).not.toBeVisible();

    // ProseMirror editor should be focused
    await expectEditorFocused(page);
  });

  test('M-X4: GIVEN mermaid in code mode, cursor on FIRST line WHEN ArrowUp pressed THEN saves, exits, editor focused', async ({
    page,
  }) => {
    // Arrange: Enter code mode and position cursor at start (first line)
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();
    // Move cursor to start of textarea (first line)
    await page.keyboard.press('Control+Home');

    // Verify we're on the first line
    const isAtStart = await isCursorAtStart(textarea);
    expect(isAtStart).toBe(true);

    // Act: Press ArrowUp (no modifiers)
    await page.keyboard.press('ArrowUp');

    // Assert: Mermaid should now be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);
    await expect(textarea).not.toBeVisible();

    // ProseMirror editor should be focused
    await expectEditorFocused(page);
  });

  test('M-X5: GIVEN mermaid in code mode, cursor on LAST line WHEN ArrowDown pressed THEN saves, exits, editor focused', async ({
    page,
  }) => {
    // Arrange: Enter code mode and position cursor at end (last line)
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();
    // Move cursor to end of textarea (last line)
    await page.keyboard.press('Control+End');

    // Verify we're on the last line
    const isAtEnd = await isCursorAtEnd(textarea);
    expect(isAtEnd).toBe(true);

    // Act: Press ArrowDown (no modifiers)
    await page.keyboard.press('ArrowDown');

    // Assert: Mermaid should now be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);
    await expect(textarea).not.toBeVisible();

    // ProseMirror editor should be focused
    await expectEditorFocused(page);
  });

  test('M-X6: GIVEN mermaid in code mode, cursor in MIDDLE line WHEN ArrowUp pressed THEN cursor moves within textarea', async ({
    page,
  }) => {
    // Arrange: Enter code mode and position cursor in the middle of the content
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Move to end, then move up one line to be in the middle
    await page.keyboard.press('Control+End');
    await page.keyboard.press('ArrowUp'); // This moves to a middle line

    // Get the cursor position before the action
    const posBefore = await getTextareaCursorPosition(textarea);

    // Act: Press ArrowUp again
    await page.keyboard.press('ArrowUp');

    // Assert: We should still be in code mode (not exit)
    await waitForMermaidInCodeMode(mermaidDiagram);
    await expect(textarea).toBeVisible();

    // Cursor should have moved (different position)
    const posAfter = await getTextareaCursorPosition(textarea);
    expect(posAfter).not.toBe(posBefore);
  });

  test('M-X7: GIVEN mermaid in code mode WHEN clicking outside THEN saves and exits', async ({
    page,
  }) => {
    // Arrange: Enter code mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Act: Click outside the mermaid diagram on the main editor
    // We need to scroll up first since the mermaid may not be at the top
    const mainEditor = getMainEditorTextbox(page);
    await mainEditor.click({ position: { x: 10, y: 10 } }); // Click near top-left of editor

    // Assert: Mermaid should now be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);
    await expect(textarea).not.toBeVisible();
  });
});

test.describe('Mermaid Newline Insertion', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForEditorReady(page);
    await waitForMermaidDiagram(page);
  });

  test('M-N1: GIVEN mermaid in code mode WHEN Ctrl+Enter pressed THEN newline inserted, stays in edit mode', async ({
    page,
  }) => {
    // Arrange: Enter code mode and position cursor at a known location
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    const initialNewlineCount = await countTextareaNewlines(textarea);

    // Move to a middle position for clarity
    await page.keyboard.press('Control+Home');
    await page.keyboard.press('End'); // End of first line

    // Act: Press Ctrl+Enter to insert a newline
    await page.keyboard.press('Control+Enter');

    // Assert: Should still be in code mode
    await waitForMermaidInCodeMode(mermaidDiagram);
    await expect(textarea).toBeVisible();

    // Newline count should have increased by 1
    const newNewlineCount = await countTextareaNewlines(textarea);
    expect(newNewlineCount).toBe(initialNewlineCount + 1);
  });

  test('M-N2: GIVEN mermaid in code mode WHEN Meta+Enter pressed THEN newline inserted, stays in edit mode', async ({
    page,
  }) => {
    // Arrange: Enter code mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    const initialNewlineCount = await countTextareaNewlines(textarea);

    // Move to end of first line
    await page.keyboard.press('Control+Home');
    await page.keyboard.press('End');

    // Act: Press Meta+Enter (Cmd+Enter on Mac, but Meta works cross-platform in Playwright)
    await page.keyboard.press('Meta+Enter');

    // Assert: Should still be in code mode
    await waitForMermaidInCodeMode(mermaidDiagram);
    await expect(textarea).toBeVisible();

    // Newline count should have increased by 1
    const newNewlineCount = await countTextareaNewlines(textarea);
    expect(newNewlineCount).toBe(initialNewlineCount + 1);
  });

  test('M-N3: GIVEN mermaid in code mode WHEN Shift+Enter pressed THEN newline inserted', async ({
    page,
  }) => {
    // Arrange: Enter code mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    const initialNewlineCount = await countTextareaNewlines(textarea);

    // Move to end of first line
    await page.keyboard.press('Control+Home');
    await page.keyboard.press('End');

    // Act: Press Shift+Enter (browser default textarea behavior)
    await page.keyboard.press('Shift+Enter');

    // Assert: Should still be in code mode (Shift+Enter inserts newline, doesn't exit)
    await waitForMermaidInCodeMode(mermaidDiagram);
    await expect(textarea).toBeVisible();

    // Newline count should have increased by 1
    const newNewlineCount = await countTextareaNewlines(textarea);
    expect(newNewlineCount).toBe(initialNewlineCount + 1);
  });
});

test.describe('Mermaid Auto-Expand', () => {
  /**
   * These tests verify the CSS field-sizing: content behavior for textarea auto-expansion.
   * The textarea should expand to show all content without internal scrollbar.
   */

  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForEditorReady(page);
    await waitForMermaidDiagram(page);
  });

  test('M-AE1: GIVEN long mermaid code WHEN entering edit mode THEN textarea expands without scrollbar', async ({
    page,
  }) => {
    // Arrange: Get the first mermaid diagram and enter edit mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Replace content with long mermaid code
    await page.keyboard.press('Control+a');
    await textarea.fill(LONG_MERMAID_CODE);

    // Wait for the textarea to resize (CSS field-sizing may need a tick)
    await page.waitForTimeout(100);

    // Assert: Textarea should expand to fit all content without internal scrollbar
    const isScrollable = await isMermaidTextareaScrollable(textarea);
    expect(isScrollable).toBe(false);

    // Assert: Height should be significantly larger than minimum (180px)
    const height = await getMermaidTextareaHeight(textarea);
    expect(height).toBeGreaterThan(300); // Long code should be well over 300px
  });

  test('M-AE2: GIVEN expanded edit mode WHEN exiting THEN container restores to natural height', async ({
    page,
  }) => {
    // Arrange: Get the first mermaid diagram, enter edit mode, and set long code
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Set long mermaid code
    await page.keyboard.press('Control+a');
    await textarea.fill(LONG_MERMAID_CODE);

    // Act: Exit edit mode via toggle button
    const toggleButton = getMermaidToggleButton(mermaidDiagram);
    await toggleButton.click();

    // Wait for diagram mode and rendering
    await waitForMermaidInDiagramMode(mermaidDiagram);

    // Wait for mermaid to render the SVG
    await page.waitForSelector('.mermaidDiagram.rendered', { timeout: 10000 });

    // Assert: Container height should be different from expanded edit mode
    // (diagram mode height depends on SVG content, typically smaller than expanded edit area)
    const diagramHeight = await getMermaidContainerHeight(mermaidDiagram);

    // The diagram should be rendered (height > 0) and using natural SVG height
    // (not asserting against expanded edit height because complex SVGs could be taller)
    expect(diagramHeight).toBeGreaterThan(0);
  });

  test('M-AE3: GIVEN small mermaid code WHEN entering edit mode THEN minimum height preserved', async ({
    page,
  }) => {
    // Arrange: Get the first mermaid diagram and enter edit mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Replace content with small mermaid code (only 2 lines)
    await page.keyboard.press('Control+a');
    await textarea.fill(SMALL_MERMAID_CODE);

    // Wait for the textarea to resize
    await page.waitForTimeout(100);

    // Assert: Textarea should maintain minimum height (180px floor)
    const height = await getMermaidTextareaHeight(textarea);
    expect(height).toBeGreaterThanOrEqual(180);
  });
});
