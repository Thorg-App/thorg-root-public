import { test, expect } from '@playwright/test';
import {
  waitForEditorReady,
  waitForWikiLinksResolved,
  getWikiLinkByDisplayText,
  getCurrentNoteTitle,
} from './helpers/editor-helpers';

/**
 * Tests for wiki-link display states and click behavior.
 *
 * These tests verify async resolution states (resolved, broken, multi-vault)
 * and navigation behavior when wiki-links are clicked.
 *
 * Test data is provided by DevBootstrapApp which has various wiki-link types:
 * - [[welcome]] - resolved single note
 * - [[does-not-exist]] - broken link
 * - [[features|the features page]] - aliased link
 * - [[shared-concept]] - multi-vault link (2 notes)
 */

// -----------------------------------------------------------------------------
// Wiki Link Display Tests
// -----------------------------------------------------------------------------

test.describe('Wiki Link Display States', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForEditorReady(page);
    await waitForWikiLinksResolved(page);
  });

  test('W-D1: GIVEN markdown with [[welcome]] WHEN rendered THEN wiki-link displays with resolved state', async ({
    page,
  }) => {
    // The DevBootstrapApp markdown contains [[welcome]] which resolves to a note

    // Find a resolved wiki-link (welcome should resolve)
    const resolvedLinks = page.locator('.wikiLink.resolved');
    await expect(resolvedLinks.first()).toBeVisible();

    // Verify at least one wiki-link has the resolved class
    const count = await resolvedLinks.count();
    expect(count).toBeGreaterThan(0);

    // Find the specific "welcome" or "Welcome Note" link (resolved title is "Welcome Note")
    // When resolved, the display text becomes the note title
    const welcomeLink = page.locator('.wikiLink.resolved', { hasText: /Welcome/ }).first();
    await expect(welcomeLink).toBeVisible();
    await expect(welcomeLink).toHaveClass(/\bresolved\b/);
  });

  test('W-D2: GIVEN markdown with [[does-not-exist]] WHEN rendered THEN wiki-link displays with broken state', async ({
    page,
  }) => {
    // The DevBootstrapApp markdown contains [[does-not-exist]] which should show as broken

    // Find the broken wiki-link
    const brokenLink = page.locator('.wikiLink.broken');
    await expect(brokenLink.first()).toBeVisible();

    // Broken links show "(create)" text
    await expect(brokenLink.first()).toContainText('(create)');

    // Verify it has the broken class
    await expect(brokenLink.first()).toHaveClass(/\bbroken\b/);
  });

  test('W-D3: GIVEN markdown with [[features|the features page]] WHEN rendered THEN alias text shown', async ({
    page,
  }) => {
    // The DevBootstrapApp markdown contains [[features|the features page]]
    // The alias "the features page" should be displayed instead of the target "features"

    // Find the wiki-link by its alias text
    const aliasedLink = getWikiLinkByDisplayText(page, 'the features page');
    await expect(aliasedLink).toBeVisible();

    // It should be resolved since "features" is a valid note
    await expect(aliasedLink).toHaveClass(/\bresolved\b/);
  });

  test('W-D4: GIVEN markdown with [[shared-concept]] WHEN rendered THEN multi-note icon shown', async ({
    page,
  }) => {
    // The DevBootstrapApp markdown contains [[shared-concept]] which resolves to 2 notes
    // This should show the WikiLinkHasMultipleTargetNotesIcon

    // Find wiki-links that have the multi-note icon (the SVG element itself has the class)
    const multiIcon = page.locator('svg.wikiLinkMultiIcon');
    await expect(multiIcon.first()).toBeVisible();

    // Verify it's the correct SVG icon with accessibility label
    await expect(multiIcon.first()).toHaveAttribute('aria-label', /2 target notes/);

    // The parent wiki-link should be resolved
    const multiVaultLink = page.locator('.wikiLink.resolved:has(.wikiLinkMultiIcon)').first();
    await expect(multiVaultLink).toBeVisible();
  });
});

// -----------------------------------------------------------------------------
// Wiki Link Click Tests
// -----------------------------------------------------------------------------

test.describe('Wiki Link Click Behavior', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForEditorReady(page);
    await waitForWikiLinksResolved(page);
  });

  test('W-C1: GIVEN resolved wiki-link WHEN clicked THEN navigation occurs', async ({
    page,
  }) => {
    // Get the initial note title
    const initialTitle = await getCurrentNoteTitle(page);
    expect(initialTitle).toBe('Dev Document'); // Initial state

    // Find a resolved wiki-link to click
    // We'll click on a "Welcome" link which should navigate to "Welcome Note"
    const welcomeLink = page.locator('.wikiLink.resolved', { hasText: /Welcome/ }).first();
    await expect(welcomeLink).toBeVisible();

    // Click the wiki-link
    await welcomeLink.click();

    // Wait for navigation to complete - the header should update
    await expect(page.locator('.dev-bootstrap-app__note-indicator')).toContainText('Welcome Note');

    // Verify the note changed
    const newTitle = await getCurrentNoteTitle(page);
    expect(newTitle).toBe('Welcome Note');
  });
});
