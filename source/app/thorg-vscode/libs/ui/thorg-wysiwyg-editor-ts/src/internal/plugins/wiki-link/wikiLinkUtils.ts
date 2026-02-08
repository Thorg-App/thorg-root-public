/**
 * Pure utility functions for wiki-link alias handling.
 *
 * These functions provide config-aware parsing and serialization
 * for wiki-link syntax with configurable alias position.
 */

import { WIKI_LINK_ALIAS_DIVIDER } from '../../constants';
import type { AliasPosition } from '@thorg/core-data-only';

/**
 * Result of extracting target and alias from regex capture groups.
 */
export interface ExtractedTargetAndAlias {
  readonly target: string;
  readonly alias: string;
}

/**
 * Extracts target and alias from regex capture groups based on alias position.
 *
 * The regex always captures: group1 = first part, group2 = second part (after |).
 * The aliasPosition determines which part is the target and which is the alias.
 *
 * @param group1 - First capture group (before |)
 * @param group2 - Second capture group (after |), undefined if no alias
 * @param aliasPosition - Configuration for alias position interpretation
 * @returns Extracted target and alias
 *
 * @example
 * // afterTarget mode: [[note|display]]
 * extractTargetAndAlias('note', 'display', 'afterTarget')
 * // -> { target: 'note', alias: 'display' }
 *
 * @example
 * // beforeTarget mode: [[display|note]]
 * extractTargetAndAlias('display', 'note', 'beforeTarget')
 * // -> { target: 'note', alias: 'display' }
 *
 * @example
 * // No alias: [[note]]
 * extractTargetAndAlias('note', undefined, 'afterTarget')
 * // -> { target: 'note', alias: '' }
 */
export function extractTargetAndAlias(
  group1: string,
  group2: string | undefined,
  aliasPosition: AliasPosition
): ExtractedTargetAndAlias {
  // No alias case: group2 is undefined
  // In both modes, group1 is the target when no alias exists
  if (group2 === undefined || group2 === '') {
    return {
      target: group1,
      alias: '',
    };
  }

  // With alias: interpret based on aliasPosition
  if (aliasPosition === 'afterTarget') {
    // [[target|alias]] -> group1 is target, group2 is alias
    return {
      target: group1,
      alias: group2,
    };
  } else {
    // beforeTarget: [[alias|target]] -> group1 is alias, group2 is target
    return {
      target: group2,
      alias: group1,
    };
  }
}

/**
 * Internal helper to serialize wiki-link bracket syntax.
 *
 * @param target - The target note identifier
 * @param alias - The display alias (empty string for no alias)
 * @param aliasPosition - Configuration for alias position
 * @param prefix - Prefix character ('' for wiki-link, '!' for transclusion)
 * @returns Serialized bracket syntax string
 */
function serializeBracketSyntax(
  target: string,
  alias: string,
  aliasPosition: AliasPosition,
  prefix: '' | '!'
): string {
  // No alias case
  if (!alias) {
    return `${prefix}[[${target}]]`;
  }

  // With alias: order depends on aliasPosition
  if (aliasPosition === 'afterTarget') {
    // [[target|alias]]
    return `${prefix}[[${target}${WIKI_LINK_ALIAS_DIVIDER}${alias}]]`;
  } else {
    // beforeTarget: [[alias|target]]
    return `${prefix}[[${alias}${WIKI_LINK_ALIAS_DIVIDER}${target}]]`;
  }
}

/**
 * Serializes a wiki-link to its markdown syntax.
 *
 * @param target - The target note identifier
 * @param alias - The display alias (empty string for no alias)
 * @param aliasPosition - Configuration for alias position
 * @returns Serialized wiki-link syntax: `[[target]]` or `[[target|alias]]` / `[[alias|target]]`
 */
export function serializeWikiLinkSyntax(
  target: string,
  alias: string,
  aliasPosition: AliasPosition
): string {
  return serializeBracketSyntax(target, alias, aliasPosition, '');
}

/**
 * Serializes a transclusion to its markdown syntax.
 *
 * @param target - The target note identifier
 * @param alias - The display alias (empty string for no alias)
 * @param aliasPosition - Configuration for alias position
 * @returns Serialized transclusion syntax: `![[target]]` or `![[target|alias]]` / `![[alias|target]]`
 */
export function serializeTransclusionSyntax(
  target: string,
  alias: string,
  aliasPosition: AliasPosition
): string {
  return serializeBracketSyntax(target, alias, aliasPosition, '!');
}
