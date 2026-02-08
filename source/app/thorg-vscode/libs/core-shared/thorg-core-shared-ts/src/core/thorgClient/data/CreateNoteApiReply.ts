import { Note } from './Note';

/**
 * Response from creating a new note.
 *
 * [createNewNote operation](thorg://notes/w5s5oq0uqukn7knyhbmq5jz)
 */
export interface CreateNoteApiReply {
  /** The created note */
  note: Note;
}
