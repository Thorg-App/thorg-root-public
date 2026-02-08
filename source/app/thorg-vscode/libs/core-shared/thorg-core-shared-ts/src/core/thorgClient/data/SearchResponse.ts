import { MatchedNotePreview } from './Note';

/**
 * Structured reason for why a note cannot be created.
 * Mirrors Kotlin NoteCreationEligibilityReason enum.
 */
export type NoteCreationEligibilityReason = 'NOTE_ALREADY_EXISTS' | 'INVALID_FILE_NAME';

/**
 * Minimal note information for navigation to existing notes.
 * Mirrors Kotlin ExistingNoteForNavigation.
 */
export interface ExistingNoteForNavigation {
  /** Note ID */
  readonly id: string;
  /** Note name (file name without extension) */
  readonly name: string;
  /** Absolute path to the vault */
  readonly vaultPath: string;
  /** Title from front-matter (for display purposes) */
  readonly title: string | null;
}

/**
 * Eligibility information for creating a new note from search.
 *
 * @AnchorPoint("anchor_point.lQE2ODmtkUzFCK7EALSQhrSF.E")
 */
export interface NoteCreationEligibility {
  /** Whether the current search query is eligible for creating a new note. */
  readonly isEligibleForNewNote: boolean;

  /**
   * The name that would be used for note creation.
   *
   * Derived from the search query (e.g., spaces become dashes).
   * Designed for post-processing scenarios such as future prefix search
   * (e.g., "^some-string" -> "some-string").
   */
  readonly noteNameForCreation: string;

  /** Human-readable reason why the note cannot be created, null when eligible. */
  readonly reasonWhyNotEligible: string | null;

  /**
   * Structured reason for ineligibility. Null when eligible.
   * Enables client-side logic without parsing reasonWhyNotEligible string.
   */
  readonly reason: NoteCreationEligibilityReason | null;

  /**
   * Existing notes when reason is NOTE_ALREADY_EXISTS.
   * Empty array otherwise. Contains minimal note info for navigation purposes.
   */
  readonly existingNotes: ExistingNoteForNavigation[];
}

/**
 * Response from the server for note search operations.
 */
export interface SearchResponse {
  /** The matched note previews from the search */
  readonly previews: MatchedNotePreview[];

  /** Eligibility information for creating a new note from this search query. */
  readonly noteCreationEligibility: NoteCreationEligibility;
}
