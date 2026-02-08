/**
 * Constants for the Thorg Markdown Editor.
 */

/**
 * Character that separates target from alias in wiki-links.
 * Example: [[target|alias]] uses '|' as the divider.
 */
export const WIKI_LINK_ALIAS_DIVIDER = '|';

/**
 * Core regex pattern for matching wiki-links without flags.
 * Captures:
 *   - Group 1: target (any char except `]` or `|`)
 *   - Group 2: alias (after `|`, if present)
 *
 * Usage:
 *   - Remark plugin: new RegExp(WIKI_LINK_PATTERN_CORE.source, 'g')
 *   - Input rule: new RegExp(WIKI_LINK_PATTERN_CORE.source + '$')
 */
export const WIKI_LINK_PATTERN_CORE = /\[\[([^\]|]+)(?:\|([^\]]+))?\]\]/;
