import { test, expect } from '@playwright/test';
import {
  waitForEditorReady,
  waitForMermaidDiagram,
  waitForMermaidInDiagramMode,
  enterMermaidEditMode,
  getMermaidToggleButton,
} from './helpers/editor-helpers';

/**
 * Tests for smart scroll positioning when exiting mermaid edit mode.
 *
 * After exiting via keyboard navigation, the viewport should adjust so the cursor
 * is approximately centered, providing better context for continued editing.
 *
 * Key behaviors:
 * - Keyboard exits (ArrowUp/Down on boundaries, Enter): trigger scroll adjustment
 * - Blur exits (click outside): NO scroll adjustment
 * - Dead zone (35%-65% of viewport): no adjustment if cursor already reasonably centered
 */

// Constants matching the implementation
const DEAD_ZONE_MIN = 0.35;
const DEAD_ZONE_MAX = 0.65;
const TARGET_RATIO = 0.50;

/**
 * Helper: Get cursor Y position relative to viewport.
 * Uses ProseMirror's selection coordinates.
 */
async function getCursorYRelativeToViewport(page: import('@playwright/test').Page): Promise<number> {
  return page.evaluate(() => {
    const editor = document.querySelector('.milkdown .ProseMirror') as HTMLElement;
    if (!editor) throw new Error('ProseMirror editor not found');

    // Find the scroll container (closest ancestor with overflowY auto/scroll)
    let scrollContainer: HTMLElement | null = editor;
    while (scrollContainer) {
      const { overflowY } = getComputedStyle(scrollContainer);
      if (overflowY === 'auto' || overflowY === 'scroll') break;
      scrollContainer = scrollContainer.parentElement;
    }
    if (!scrollContainer) {
      scrollContainer = document.scrollingElement as HTMLElement ?? document.documentElement;
    }

    // Get cursor position via window selection
    const selection = window.getSelection();
    if (!selection || selection.rangeCount === 0) throw new Error('No selection');

    const range = selection.getRangeAt(0);
    const rect = range.getBoundingClientRect();
    const containerRect = scrollContainer.getBoundingClientRect();

    return rect.top - containerRect.top;
  });
}

/**
 * Helper: Get viewport height of the scroll container.
 */
async function getViewportHeight(page: import('@playwright/test').Page): Promise<number> {
  return page.evaluate(() => {
    const editor = document.querySelector('.milkdown .ProseMirror') as HTMLElement;
    if (!editor) throw new Error('ProseMirror editor not found');

    // Find the scroll container
    let scrollContainer: HTMLElement | null = editor;
    while (scrollContainer) {
      const { overflowY } = getComputedStyle(scrollContainer);
      if (overflowY === 'auto' || overflowY === 'scroll') break;
      scrollContainer = scrollContainer.parentElement;
    }
    if (!scrollContainer) {
      scrollContainer = document.scrollingElement as HTMLElement ?? document.documentElement;
    }

    return scrollContainer.clientHeight;
  });
}

/**
 * Helper: Get current scroll position of the scroll container.
 */
async function getScrollPosition(page: import('@playwright/test').Page): Promise<number> {
  return page.evaluate(() => {
    const editor = document.querySelector('.milkdown .ProseMirror') as HTMLElement;
    if (!editor) throw new Error('ProseMirror editor not found');

    // Find the scroll container
    let scrollContainer: HTMLElement | null = editor;
    while (scrollContainer) {
      const { overflowY } = getComputedStyle(scrollContainer);
      if (overflowY === 'auto' || overflowY === 'scroll') break;
      scrollContainer = scrollContainer.parentElement;
    }
    if (!scrollContainer) {
      scrollContainer = document.scrollingElement as HTMLElement ?? document.documentElement;
    }

    return scrollContainer.scrollTop;
  });
}

/**
 * Helper: Scroll to position the mermaid diagram at a specific viewport ratio.
 * Returns the scroll position used.
 */
async function scrollMermaidToViewportRatio(
  page: import('@playwright/test').Page,
  targetRatio: number
): Promise<void> {
  await page.evaluate((ratio) => {
    const mermaid = document.querySelector('.mermaidDiagram') as HTMLElement;
    if (!mermaid) throw new Error('Mermaid diagram not found');

    // Find the scroll container
    const editor = document.querySelector('.milkdown .ProseMirror') as HTMLElement;
    let scrollContainer: HTMLElement | null = editor;
    while (scrollContainer) {
      const { overflowY } = getComputedStyle(scrollContainer);
      if (overflowY === 'auto' || overflowY === 'scroll') break;
      scrollContainer = scrollContainer.parentElement;
    }
    if (!scrollContainer) {
      scrollContainer = document.scrollingElement as HTMLElement ?? document.documentElement;
    }

    const mermaidRect = mermaid.getBoundingClientRect();
    const containerRect = scrollContainer.getBoundingClientRect();
    const viewportHeight = scrollContainer.clientHeight;

    // Current position of mermaid bottom relative to container top
    const currentMermaidBottomInViewport = mermaidRect.bottom - containerRect.top;

    // Target: position the cursor (which will be at mermaid bottom after exit) at targetRatio
    const targetCursorY = viewportHeight * ratio;
    const scrollDelta = currentMermaidBottomInViewport - targetCursorY;

    scrollContainer.scrollBy({ top: scrollDelta, behavior: 'instant' });
  }, targetRatio);

  // Wait for scroll to settle
  await page.waitForTimeout(50);
}

test.describe('Mermaid Smart Scroll Positioning', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForEditorReady(page);
    await waitForMermaidDiagram(page);
  });

  test('M-SP1: GIVEN cursor will be below dead zone (>65%) WHEN exit via ArrowDown THEN cursor scrolls to approximately center', async ({
    page,
  }) => {
    // Arrange: Get mermaid and enter edit mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Position cursor at end (last line)
    await page.keyboard.press('Control+End');

    // Scroll the page so the mermaid is near the bottom of the viewport (>65%)
    await scrollMermaidToViewportRatio(page, 0.85);

    // Record scroll position before exit
    const scrollBefore = await getScrollPosition(page);

    // Act: Press ArrowDown to exit (cursor on last line)
    await page.keyboard.press('ArrowDown');

    // Wait for scroll adjustment
    await page.waitForTimeout(100);

    // Assert: Should be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);

    // Scroll position should have changed (scroll down was applied to center cursor)
    const scrollAfter = await getScrollPosition(page);
    expect(scrollAfter).not.toBe(scrollBefore);

    // Cursor should now be approximately centered (within reasonable tolerance)
    const cursorY = await getCursorYRelativeToViewport(page);
    const viewportHeight = await getViewportHeight(page);
    const cursorRatio = cursorY / viewportHeight;

    // Allow some tolerance since the exact position depends on the cursor being placed
    // near the mermaid node. Should be closer to center than the original 85%.
    expect(cursorRatio).toBeGreaterThan(DEAD_ZONE_MIN - 0.1);
    expect(cursorRatio).toBeLessThan(DEAD_ZONE_MAX + 0.1);
  });

  test('M-SP2: GIVEN cursor will be above dead zone (<35%) WHEN exit via ArrowUp THEN cursor scrolls to approximately center', async ({
    page,
  }) => {
    // Arrange: Get mermaid and enter edit mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Position cursor at start (first line)
    await page.keyboard.press('Control+Home');

    // Scroll the page so the mermaid is near the top of the viewport (<35%)
    await scrollMermaidToViewportRatio(page, 0.15);

    // Record scroll position before exit
    const scrollBefore = await getScrollPosition(page);

    // Act: Press ArrowUp to exit (cursor on first line)
    await page.keyboard.press('ArrowUp');

    // Wait for scroll adjustment
    await page.waitForTimeout(100);

    // Assert: Should be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);

    // Scroll position should have changed (scroll up was applied to center cursor)
    const scrollAfter = await getScrollPosition(page);
    expect(scrollAfter).not.toBe(scrollBefore);

    // Cursor should now be approximately centered
    const cursorY = await getCursorYRelativeToViewport(page);
    const viewportHeight = await getViewportHeight(page);
    const cursorRatio = cursorY / viewportHeight;

    expect(cursorRatio).toBeGreaterThan(DEAD_ZONE_MIN - 0.1);
    expect(cursorRatio).toBeLessThan(DEAD_ZONE_MAX + 0.1);
  });

  test('M-SP3: GIVEN cursor will be in dead zone (35%-65%) WHEN exit via Enter THEN no scroll adjustment', async ({
    page,
  }) => {
    // Arrange: Get mermaid and enter edit mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Scroll the page so the mermaid is in the center of the viewport (within dead zone)
    await scrollMermaidToViewportRatio(page, TARGET_RATIO);

    // Record scroll position before exit
    const scrollBefore = await getScrollPosition(page);

    // Act: Press Enter to exit
    await page.keyboard.press('Enter');

    // Wait for any potential scroll adjustment
    await page.waitForTimeout(100);

    // Assert: Should be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);

    // Scroll position should NOT have changed (cursor was already in dead zone)
    const scrollAfter = await getScrollPosition(page);
    expect(scrollAfter).toBe(scrollBefore);
  });

  test('M-SP4: GIVEN mermaid in code mode WHEN exit via blur (toggle button) THEN no scroll adjustment', async ({
    page,
  }) => {
    // Arrange: Get mermaid and enter edit mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Scroll the page so the mermaid is near the bottom (would trigger scroll if keyboard exit)
    await scrollMermaidToViewportRatio(page, 0.85);

    // Record scroll position before exit
    const scrollBefore = await getScrollPosition(page);

    // Act: Click toggle button to exit (this is NOT a keyboard navigation exit)
    // Note: clicking elsewhere in the editor causes ProseMirror to scroll to the click position,
    // which makes it difficult to test scroll preservation. Toggle button exit is cleaner.
    const toggleButton = getMermaidToggleButton(mermaidDiagram);
    await toggleButton.click();

    // Wait for any potential scroll adjustment
    await page.waitForTimeout(100);

    // Assert: Should be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);
    await expect(textarea).not.toBeVisible();

    // Scroll position should NOT have changed (non-keyboard exit does not trigger smart scroll)
    const scrollAfter = await getScrollPosition(page);
    expect(scrollAfter).toBe(scrollBefore);
  });

  test('M-SP5: GIVEN cursor will be below dead zone WHEN exit via Enter THEN cursor scrolls to approximately center', async ({
    page,
  }) => {
    // Arrange: Get mermaid and enter edit mode
    const mermaidDiagram = await waitForMermaidDiagram(page);
    const textarea = await enterMermaidEditMode(mermaidDiagram, 'toggle');
    await textarea.focus();

    // Scroll the page so the mermaid is near the bottom of the viewport (>65%)
    await scrollMermaidToViewportRatio(page, 0.80);

    // Record scroll position before exit
    const scrollBefore = await getScrollPosition(page);

    // Act: Press Enter to exit (this also triggers smart scroll)
    await page.keyboard.press('Enter');

    // Wait for scroll adjustment
    await page.waitForTimeout(100);

    // Assert: Should be in diagram mode
    await waitForMermaidInDiagramMode(mermaidDiagram);

    // Scroll position should have changed
    const scrollAfter = await getScrollPosition(page);
    expect(scrollAfter).not.toBe(scrollBefore);

    // Cursor should now be approximately centered
    const cursorY = await getCursorYRelativeToViewport(page);
    const viewportHeight = await getViewportHeight(page);
    const cursorRatio = cursorY / viewportHeight;

    expect(cursorRatio).toBeGreaterThan(DEAD_ZONE_MIN - 0.1);
    expect(cursorRatio).toBeLessThan(DEAD_ZONE_MAX + 0.1);
  });
});
