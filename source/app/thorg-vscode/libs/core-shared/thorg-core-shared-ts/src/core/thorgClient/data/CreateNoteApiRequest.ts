/**
 * Request to create a new note.
 *
 * [createNewNote operation](thorg://notes/w5s5oq0uqukn7knyhbmq5jz)
 */
export interface CreateNoteApiRequest {
  /** Note name without .md extension */
  noteName: string;

  /** Absolute path to the vault */
  vaultPath: string;
}
