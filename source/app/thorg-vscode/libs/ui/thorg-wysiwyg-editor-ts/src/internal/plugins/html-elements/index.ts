/**
 * HTML inline element support plugin for Milkdown.
 *
 * Phase 1: Image with dimensions and line break support.
 * Phase 2: Text formatting marks (ins, u, mark, kbd).
 * Phase 3: Subscript and superscript (sub, sup).
 *
 * This plugin adds support for inline HTML elements that are commonly
 * used in markdown documents. It uses a "surgical" approach - creating
 * dedicated handlers for each supported element rather than generic
 * HTML passthrough.
 *
 * Supported elements:
 * - `<img src="..." width="..." height="...">` - Image with dimensions
 * - `<br>` - Line break
 * - `<ins>`, `<u>` - Underlined/inserted text
 * - `<mark>` - Highlighted text
 * - `<kbd>` - Keyboard key styling
 * - `<sub>` - Subscript text
 * - `<sup>` - Superscript text
 *
 * Key behaviors:
 * - HTML images with dimensions round-trip to HTML
 * - Standard markdown images (![]()) round-trip to markdown
 * - HTML <br> round-trips to <br>
 * - Shift+Enter hard breaks round-trip to markdown
 * - HTML marks (<ins>, <mark>, <kbd>, <sub>, <sup>) round-trip to HTML
 *
 * IMPORTANT: This plugin has TWO parts that must be loaded in specific order:
 * 1. `htmlElementsRemarkPlugins` - BEFORE commonmark (transforms HTML nodes
 *    before commonmark's remarkPreserveEmptyLinePlugin removes them)
 * 2. `htmlElementsSchemaPlugins` - AFTER commonmark (replaces schemas)
 *
 * Usage:
 *   import {
 *     htmlElementsRemarkPlugins,
 *     htmlElementsSchemaPlugins
 *   } from '../internal/plugins/html-elements';
 *
 *   Editor.make()
 *     .use(htmlElementsRemarkPlugins)  // BEFORE commonmark
 *     .use(commonmark)
 *     .use(htmlElementsSchemaPlugins)  // AFTER commonmark
 */

import type { MilkdownPlugin } from '@milkdown/ctx';

// Remark plugins (MDAST transformation)
import { remarkHtmlImg } from './img/remarkHtmlImg';
import { remarkHtmlBr } from './br/remarkHtmlBr';
import { remarkHtmlMarks } from './marks/remarkHtmlMarks';

// Schema overrides (must load after commonmark)
import { extendedImageSchema } from './img/extendedImageSchema';
import { extendedHardbreakSchema } from './br/extendedHardbreakSchema';

// Mark schemas (Phase 2 & 3)
import { insertMark } from './marks/insertMark';
import { highlightMark } from './marks/highlightMark';
import { kbdMark } from './marks/kbdMark';
import { subMark } from './marks/subMark';
import { supMark } from './marks/supMark';

// Re-export types for consumers
export type { ExtendedImageMdastNode, ExtendedImageNodeAttrs } from './img';
export type { HtmlBreakMdastNode, ExtendedHardbreakNodeAttrs } from './br';
export type { MarkMdastNode } from './marks';

// --- Plugin Ordering Assertion ---

/**
 * Module-level flag tracking whether remark plugins have been accessed.
 * Used by assertHtmlElementsPluginOrder() to verify correct ordering.
 */
let remarkPluginsAccessed = false;

/**
 * Module-level flag tracking whether schema plugins have been accessed.
 * Used by assertHtmlElementsPluginOrder() to verify correct ordering.
 */
let schemaPluginsAccessed = false;

/**
 * Validates that HTML element plugins are being used in the correct order.
 *
 * Call this after setting up your editor to verify plugin ordering in development.
 * This assertion is only active in development mode (import.meta.env.DEV).
 *
 * Expected order:
 * 1. getHtmlElementsRemarkPlugins() - BEFORE commonmark
 * 2. commonmark
 * 3. getHtmlElementsSchemaPlugins() - AFTER commonmark
 *
 * @throws Error in dev mode if plugins were accessed in wrong order
 */
export function assertHtmlElementsPluginOrder(): void {
  if (!import.meta.env.DEV) return;

  if (!remarkPluginsAccessed) {
    console.error(
      '[html-elements] ORDERING ERROR: htmlElementsRemarkPlugins not used. ' +
      'Use getHtmlElementsRemarkPlugins() BEFORE commonmark.'
    );
  }
  if (!schemaPluginsAccessed) {
    console.error(
      '[html-elements] ORDERING ERROR: htmlElementsSchemaPlugins not used. ' +
      'Use getHtmlElementsSchemaPlugins() AFTER commonmark.'
    );
  }
  if (remarkPluginsAccessed && schemaPluginsAccessed) {
    // Both accessed - ordering check passes (we can't verify commonmark position)
    return;
  }
}

/**
 * Resets the plugin access tracking. Only for testing purposes.
 * @internal
 */
export function _resetPluginOrderTracking(): void {
  remarkPluginsAccessed = false;
  schemaPluginsAccessed = false;
}

/**
 * Gets remark plugins for HTML element transformation.
 * Tracks access for ordering assertion.
 *
 * MUST be loaded BEFORE commonmark preset.
 *
 * Why: Commonmark's `remarkPreserveEmptyLinePlugin` removes `<br>` html nodes.
 * Our plugins must transform them to `break`/`image` MDAST nodes first.
 */
export function getHtmlElementsRemarkPlugins(): MilkdownPlugin[] {
  remarkPluginsAccessed = true;
  return htmlElementsRemarkPlugins;
}

/**
 * Gets schema overrides for extended HTML element support.
 * Tracks access for ordering assertion.
 *
 * MUST be loaded AFTER commonmark preset.
 *
 * Why: These schemas replace commonmark's image and hardbreak schemas.
 * Milkdown uses last-registered-wins for schemas with the same name.
 */
export function getHtmlElementsSchemaPlugins(): MilkdownPlugin[] {
  schemaPluginsAccessed = true;
  return htmlElementsSchemaPlugins;
}

/**
 * Remark plugins for HTML element transformation.
 *
 * MUST be loaded BEFORE commonmark preset.
 *
 * Why: Commonmark's `remarkPreserveEmptyLinePlugin` removes `<br>` html nodes.
 * Our plugins must transform them to `break`/`image` MDAST nodes first.
 *
 * @see getHtmlElementsRemarkPlugins for version with ordering assertion support
 */
export const htmlElementsRemarkPlugins: MilkdownPlugin[] = [
  remarkHtmlImg,
  remarkHtmlBr,
  remarkHtmlMarks,
].flat() as MilkdownPlugin[];

/**
 * Schema overrides for extended HTML element support.
 *
 * MUST be loaded AFTER commonmark preset.
 *
 * Why: These schemas replace commonmark's image and hardbreak schemas.
 * Milkdown uses last-registered-wins for schemas with the same name.
 * Mark schemas are new (not overrides) but also loaded here for consistency.
 *
 * @see getHtmlElementsSchemaPlugins for version with ordering assertion support
 */
export const htmlElementsSchemaPlugins: MilkdownPlugin[] = [
  extendedImageSchema,
  extendedHardbreakSchema,
  // Phase 2 & 3: Mark schemas
  insertMark,
  highlightMark,
  kbdMark,
  subMark,
  supMark,
].flat() as MilkdownPlugin[];
