/**
 * Shared helper utilities for Playwright E2E tests.
 *
 * These helpers encapsulate common patterns for interacting with the
 * ThorgMarkdownEditor in E2E tests, eliminating duplication and
 * providing reliable wait conditions.
 */

import { Page, Locator, expect } from '@playwright/test';

// -----------------------------------------------------------------------------
// Navigation Helpers
// -----------------------------------------------------------------------------

/**
 * Navigates to the editor with a specific test fixture loaded.
 * Fixtures provide focused, minimal content for specific test scenarios.
 *
 * @param page - Playwright page object
 * @param fixtureId - The fixture ID to load (e.g., 'simple-table', 'mermaid-with-paragraphs')
 * @see src/internal/dev/test-fixtures.ts for available fixtures
 */
export async function gotoWithFixture(page: Page, fixtureId: string): Promise<void> {
  await page.goto(`/?fixture=${fixtureId}`);
  await waitForEditorReady(page);
}

// -----------------------------------------------------------------------------
// Wait Helpers
// -----------------------------------------------------------------------------

/**
 * Waits for the Milkdown editor to be fully loaded and ready.
 * This should be called in beforeEach after page.goto('/').
 */
export async function waitForEditorReady(page: Page): Promise<void> {
  await page.waitForSelector('.milkdown', { timeout: 10000 });
}

/**
 * Waits for a mermaid diagram to be present in the editor.
 * Returns the first mermaid diagram locator.
 */
export async function waitForMermaidDiagram(page: Page): Promise<Locator> {
  await page.waitForSelector('.mermaidDiagram', { timeout: 10000 });
  return page.locator('.mermaidDiagram').first();
}

/**
 * Waits for the mermaid diagram to be in diagram mode (showing rendered SVG).
 * The component uses class `.mermaidDiagram.diagram`.
 */
export async function waitForMermaidInDiagramMode(
  mermaidLocator: Locator
): Promise<void> {
  await expect(mermaidLocator).toHaveClass(/\bdiagram\b/);
}

/**
 * Waits for the mermaid diagram to be in code mode (showing textarea).
 * The component uses class `.mermaidDiagram.code`.
 */
export async function waitForMermaidInCodeMode(
  mermaidLocator: Locator
): Promise<void> {
  await expect(mermaidLocator).toHaveClass(/\bcode\b/);
}

/**
 * Waits for the mermaid diagram to have completed rendering.
 * The component uses class `.mermaidDiagram.rendered`.
 */
export async function waitForMermaidRendered(
  mermaidLocator: Locator
): Promise<void> {
  await expect(mermaidLocator).toHaveClass(/\brendered\b/);
}

// -----------------------------------------------------------------------------
// Mermaid Interaction Helpers
// -----------------------------------------------------------------------------

/** Methods for entering mermaid edit mode */
export type MermaidEntryMethod = 'toggle' | 'doubleclick';

/**
 * Enters mermaid edit (code) mode using the specified method.
 * Returns the textarea locator that is now visible.
 *
 * @param mermaidLocator - The mermaid diagram locator
 * @param method - How to enter edit mode: 'toggle' (button) or 'doubleclick' (diagram)
 * @returns The textarea locator in code mode
 */
export async function enterMermaidEditMode(
  mermaidLocator: Locator,
  method: MermaidEntryMethod
): Promise<Locator> {
  if (method === 'toggle') {
    const toggleButton = getMermaidToggleButton(mermaidLocator);
    await toggleButton.click();
  } else {
    // doubleclick
    const diagramContent = getMermaidDiagramContent(mermaidLocator);
    await diagramContent.dblclick();
  }

  // Wait for textarea to be visible (code mode)
  const textarea = mermaidLocator.locator('.mermaidDiagramTextarea');
  await expect(textarea).toBeVisible();

  // Verify we're in code mode
  await waitForMermaidInCodeMode(mermaidLocator);

  return textarea;
}

/**
 * Gets the mermaid textarea locator from a mermaid diagram.
 * Does NOT wait for visibility - use enterMermaidEditMode for that.
 */
export function getMermaidTextarea(mermaidLocator: Locator): Locator {
  return mermaidLocator.locator('.mermaidDiagramTextarea');
}

/**
 * Gets the computed height of a mermaid textarea in pixels.
 */
export async function getMermaidTextareaHeight(textarea: Locator): Promise<number> {
  return textarea.evaluate((el) => el.getBoundingClientRect().height);
}

/**
 * Gets the computed height of a mermaid container in pixels.
 */
export async function getMermaidContainerHeight(mermaid: Locator): Promise<number> {
  return mermaid.evaluate((el) => el.getBoundingClientRect().height);
}

/**
 * Checks if a mermaid textarea has internal scrollbar (scrollHeight > clientHeight).
 * Returns true if the content overflows and requires scrolling.
 */
export async function isMermaidTextareaScrollable(textarea: Locator): Promise<boolean> {
  return textarea.evaluate((el) => el.scrollHeight > el.clientHeight);
}

/**
 * Gets the mermaid toggle button locator from a mermaid diagram.
 */
export function getMermaidToggleButton(mermaidLocator: Locator): Locator {
  return mermaidLocator.locator('.mermaidDiagramToggle');
}

/**
 * Gets the mermaid diagram content locator (the rendered SVG area).
 */
export function getMermaidDiagramContent(mermaidLocator: Locator): Locator {
  return mermaidLocator.locator('.mermaidDiagramContent');
}

/**
 * Exits mermaid edit mode by clicking the toggle button.
 * Waits for diagram mode to be active.
 */
export async function exitMermaidViaToggle(
  mermaidLocator: Locator
): Promise<void> {
  const toggleButton = getMermaidToggleButton(mermaidLocator);
  await toggleButton.click();
  await waitForMermaidInDiagramMode(mermaidLocator);
}

// -----------------------------------------------------------------------------
// Cursor & Selection Helpers
// -----------------------------------------------------------------------------

/**
 * Gets the current cursor position (selectionStart) in a textarea.
 */
export async function getTextareaCursorPosition(
  textarea: Locator
): Promise<number> {
  return textarea.evaluate((el) => (el as HTMLTextAreaElement).selectionStart);
}

/**
 * Gets the current selection end position in a textarea.
 */
export async function getTextareaSelectionEnd(
  textarea: Locator
): Promise<number> {
  return textarea.evaluate((el) => (el as HTMLTextAreaElement).selectionEnd);
}

/**
 * Checks if the cursor is at the start of the textarea.
 */
export async function isCursorAtStart(textarea: Locator): Promise<boolean> {
  const pos = await getTextareaCursorPosition(textarea);
  return pos === 0;
}

/**
 * Checks if the cursor is at the end of the textarea.
 */
export async function isCursorAtEnd(textarea: Locator): Promise<boolean> {
  const pos = await getTextareaCursorPosition(textarea);
  const value = await textarea.inputValue();
  return pos === value.length;
}

// -----------------------------------------------------------------------------
// Focus Helpers
// -----------------------------------------------------------------------------

/**
 * Gets the main ProseMirror editor textbox locator.
 * The main editor has contenteditable="true" while transclusion embeds have contenteditable="false".
 */
export function getMainEditorTextbox(page: Page): Locator {
  return page.locator('.milkdown [role="textbox"][contenteditable="true"]').first();
}

/**
 * Waits for the main ProseMirror editor to be focused.
 * Uses toHaveAttribute instead of toBeFocused to avoid strict mode issues.
 */
export async function expectEditorFocused(page: Page): Promise<void> {
  const mainEditor = getMainEditorTextbox(page);
  // Check that the main editor contains the active element or is focused
  // The editor has a specific class when focused
  await expect(mainEditor).toBeFocused({ timeout: 5000 });
}

/**
 * Focuses the ProseMirror editor by clicking on it.
 * Uses the main editable editor (not transclusion embeds).
 */
export async function focusProseMirrorEditor(page: Page): Promise<void> {
  const mainEditor = getMainEditorTextbox(page);
  await mainEditor.click();
}

// -----------------------------------------------------------------------------
// Content Helpers
// -----------------------------------------------------------------------------

/**
 * Counts the number of newlines in a textarea's content.
 * Useful for verifying newline insertion behavior.
 */
export async function countTextareaNewlines(textarea: Locator): Promise<number> {
  const value = await textarea.inputValue();
  return (value.match(/\n/g) || []).length;
}

// -----------------------------------------------------------------------------
// Wiki Link Helpers
// -----------------------------------------------------------------------------

/**
 * Waits for wiki-links to finish loading (no longer in loading state).
 * Wiki-links resolve asynchronously, so we wait for non-loading state.
 */
export async function waitForWikiLinksResolved(page: Page): Promise<void> {
  // Wait until at least one wiki-link is NOT in loading state
  await page.waitForSelector('.wikiLink:not(.loading)', { timeout: 10000 });
  // Wait for the resolved or broken class to appear
  await page.waitForSelector('.wikiLink.resolved, .wikiLink.broken', { timeout: 10000 });
}

/**
 * Gets a wiki-link locator by matching its displayed text content.
 * The displayed text could be alias, resolved title, or target name.
 */
export function getWikiLinkByDisplayText(page: Page, displayText: string): Locator {
  return page.locator('.wikiLink', { hasText: displayText }).first();
}

/**
 * Gets the "Current Note" indicator text from the DevBootstrapApp header.
 * Used to verify navigation occurred.
 */
export async function getCurrentNoteTitle(page: Page): Promise<string> {
  const noteIndicator = page.locator('.dev-bootstrap-app__note-indicator');
  const text = await noteIndicator.textContent();
  // Format is "Current Note: {title}" - extract just the title
  return text?.replace('Current Note:', '').trim() ?? '';
}

// -----------------------------------------------------------------------------
// Table Helpers
// -----------------------------------------------------------------------------

/**
 * Waits for a table to be present in the editor.
 * Returns the first table locator.
 */
export async function waitForTable(page: Page): Promise<Locator> {
  await page.waitForSelector('.milkdown table', { timeout: 10000 });
  return page.locator('.milkdown table').first();
}

/**
 * Gets all table cells (th and td) in a table.
 */
export function getTableCells(table: Locator): Locator {
  return table.locator('td, th');
}

/**
 * Clicks on a specific table cell to focus it.
 * Cells are 0-indexed, counting across rows.
 */
export async function clickTableCell(table: Locator, cellIndex: number): Promise<void> {
  const cells = getTableCells(table);
  const cell = cells.nth(cellIndex);
  await cell.click();
}

/**
 * Gets the row and column index of the currently focused cell.
 * Returns { row, col } or null if no cell is focused.
 */
export async function getFocusedCellPosition(page: Page): Promise<{ row: number; col: number } | null> {
  return page.evaluate(() => {
    const selection = window.getSelection();
    if (!selection || selection.rangeCount === 0) return null;

    const range = selection.getRangeAt(0);
    let node: Node | null = range.startContainer;

    // Walk up to find the td/th element
    while (node && node.nodeName !== 'TD' && node.nodeName !== 'TH') {
      node = node.parentNode;
    }

    if (!node || (node.nodeName !== 'TD' && node.nodeName !== 'TH')) {
      return null;
    }

    const cell = node as HTMLTableCellElement;
    const row = cell.parentElement as HTMLTableRowElement;
    const table = row?.parentElement?.closest('table');

    if (!row || !table) return null;

    const rowIndex = Array.from(table.querySelectorAll('tr')).indexOf(row);
    const colIndex = Array.from(row.cells).indexOf(cell);

    return { row: rowIndex, col: colIndex };
  });
}
