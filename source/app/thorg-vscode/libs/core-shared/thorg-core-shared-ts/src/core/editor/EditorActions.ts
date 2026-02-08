import { ExistingNoteForNavigation, MatchedNotePreview, Note } from '../thorgClient';

export interface EditorActions {
  openNoteInEditor(notePreview: MatchedNotePreview): void;

  /**
   * Open a note in the editor.
   * Used when we have a full Note object (e.g., after creating a new note).
   */
  openNote(note: Note): void;

  /**
   * Open an existing note in the editor.
   * Used for navigation from cannot-create items to existing notes.
   */
  openExistingNote(existingNote: ExistingNoteForNavigation): void;
}
