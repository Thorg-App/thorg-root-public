/**
 * Wiki link type definitions for Thorg.
 * These interfaces define the contract between editors and the
 * note resolution system.
 */

import type { Branded } from '../type';

/**
 * Path to a note. The semantic meaning varies by context:
 * - **File system**: Absolute file path to the note file (e.g., `/home/user/vault/note.md`)
 * - **Web**: URL path to the note resource
 *
 * This is NOT a general-purpose file path type -- it specifically represents
 * the location of a note within the system.
 */
export type NotePath = Branded<string, 'NotePath'>;

/**
 * Alias position configuration for wiki-link syntax.
 * - `afterTarget`: `[[target|alias]]` (Obsidian/Wikipedia style)
 * - `beforeTarget`: `[[alias|target]]` (some other wiki systems)
 */
export type AliasPosition = 'afterTarget' | 'beforeTarget';

/**
 * Configuration options for wiki-link parsing and serialization.
 */
export interface WikiLinkConfig {
  /** Position of the alias relative to the target in [[...]] syntax. */
  readonly aliasPosition: AliasPosition;
}

/**
 * Default wiki-link configuration.
 * Uses `afterTarget` (Obsidian style): `[[target|alias]]`
 */
export const DEFAULT_WIKI_LINK_CONFIG: WikiLinkConfig = {
  aliasPosition: 'afterTarget',
};

/**
 * Strongly-typed representation of a wiki link target.
 * Parsed from [[target]] or [[target|alias]] syntax.
 */
export interface WikiLinkTarget {
  /**
   * The wiki link reference text (e.g., 'welcome' from [[welcome]]).
   * Used as lookup key to resolve the note. This is NOT the note's unique ID.
   */
  readonly target: string;
  /** Optional display alias from [[target|alias]] syntax */
  readonly alias?: string;
  /** Present when user selected a specific note from a multi-note dropdown. */
  readonly selectedNoteId?: string;
}

/**
 * Metadata for a note resolved from a wiki link.
 * Used for display (title), navigation (path), loop detection (id),
 * and vault identification (vaultName).
 */
export interface WikiLinkMetadata {
  /** Display title for the note */
  readonly title: string;
  /** Unique note identifier (used for loop detection) */
  readonly id: string;
  /** Human-readable vault name identifying which vault the note belongs to */
  readonly vaultName: string;
  /** Location of the note (absolute file path on disk, or URL in web context) */
  readonly path: NotePath;
}

/**
 * Content of a note for transclusion rendering.
 */
export interface NoteContent {
  /** Raw Markdown content without frontmatter. Milkdown renders this directly. */
  readonly rawMarkdownWithoutFrontmatter: string;
  /** Human-readable vault name identifying which vault the note belongs to */
  readonly vaultName: string;
}

/**
 * Bundles metadata and content for a single resolved transclusion note.
 */
export interface TransclusionNote {
  readonly metadata: WikiLinkMetadata;
  readonly content: NoteContent;
}

/**
 * Resolver interface for wiki link operations.
 * Consumer implements this to provide note lookup functionality.
 *
 * Return type conventions:
 * - Empty array (`[]`): no notes found for the target.
 * - Single-element array: one note found (single-vault).
 * - Multi-element array: multiple notes from different vaults.
 */
export interface WikiLinkResolver {
  /**
   * Get note metadata for wiki link display and loop detection.
   * @param wikiLinkTarget - The parsed wiki link target
   * @returns Array of metadata entries; empty if not found.
   */
  getMetadataForWikiLink(wikiLinkTarget: WikiLinkTarget): Promise<readonly WikiLinkMetadata[]>;

  /**
   * Get bundled metadata + content for transclusion rendering.
   * @param wikiLinkTarget - The parsed wiki link target
   * @returns Array of transclusion notes; empty if not found.
   */
  getTransclusionContent(wikiLinkTarget: WikiLinkTarget): Promise<readonly TransclusionNote[]>;
}
