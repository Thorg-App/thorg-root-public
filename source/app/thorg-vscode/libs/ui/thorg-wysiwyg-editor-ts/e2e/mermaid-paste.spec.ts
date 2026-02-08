import { test, expect } from '@playwright/test';
import {
  waitForEditorReady,
  waitForMermaidDiagram,
  enterMermaidEditMode,
} from './helpers/editor-helpers';

/**
 * Tests for paste functionality within the Mermaid diagram edit area.
 *
 * Bug report: Paste into Mermaid edit area puts text at end of document instead of
 * at cursor position within the textarea.
 *
 * Investigation: These tests verify the current behavior to determine if/when the bug occurs.
 */
test.describe('Mermaid Paste Functionality', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForEditorReady(page);
    await waitForMermaidDiagram(page);
  });

  test('GIVEN mermaid diagram in edit mode WHEN pasting at cursor start THEN paste appears at cursor position', async ({
    page,
  }) => {
    // Find a mermaid diagram and enter edit mode via toggle button
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');

    // Focus the textarea and position cursor at the start
    await textarea.focus();
    await textarea.click();

    // Move cursor to start of textarea
    await page.keyboard.press('Control+Home');

    // Copy text to clipboard and paste
    const textToPaste = 'PASTED_TEXT_HERE';
    await page.evaluate((text) => navigator.clipboard.writeText(text), textToPaste);

    // Paste using Ctrl+V
    await page.keyboard.press('Control+v');

    // Wait for the paste to be reflected in the textarea value
    await expect(textarea).toHaveValue(new RegExp(`^${textToPaste}`));

    // Get the new textarea value
    const newValue = await textarea.inputValue();

    // The expectation: paste should work in the textarea (at the start since we moved cursor there)
    expect(newValue.startsWith(textToPaste)).toBe(true);
  });

  test('GIVEN mermaid textarea with selected text WHEN pasting THEN selection is replaced', async ({
    page,
  }) => {
    // Find a mermaid diagram and enter edit mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');

    // Focus and select all text
    await textarea.focus();
    await page.keyboard.press('Control+a');

    // Paste to replace selection
    const textToPaste = 'graph LR\n    REPLACED --> CONTENT';
    await page.evaluate((text) => navigator.clipboard.writeText(text), textToPaste);
    await page.keyboard.press('Control+v');

    // Wait for the paste to be reflected - the value should now exactly equal the pasted text
    await expect(textarea).toHaveValue(textToPaste);

    // Verify the selection was replaced
    const newValue = await textarea.inputValue();

    // The pasted text should have replaced the selection
    expect(newValue).toBe(textToPaste);
  });

  test('GIVEN mermaid textarea WHEN pasting in middle of text THEN paste appears at cursor position', async ({
    page,
  }) => {
    // Find a mermaid diagram and enter edit mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');

    // Focus and position cursor after "graph " (6 characters)
    await textarea.focus();
    await page.keyboard.press('Control+Home');
    // Move right 6 characters to be after "graph "
    for (let i = 0; i < 6; i++) {
      await page.keyboard.press('ArrowRight');
    }

    // Paste in the middle
    const textToPaste = 'MIDDLE_PASTE';
    await page.evaluate((text) => navigator.clipboard.writeText(text), textToPaste);
    await page.keyboard.press('Control+v');

    // Wait for the paste to be reflected in the textarea
    await expect(textarea).toHaveValue(/graph MIDDLE_PASTE/);

    // Get the new value
    const newValue = await textarea.inputValue();

    // Verify paste happened at correct position (after "graph ")
    expect(newValue).toContain('graph MIDDLE_PASTE');
  });
});
