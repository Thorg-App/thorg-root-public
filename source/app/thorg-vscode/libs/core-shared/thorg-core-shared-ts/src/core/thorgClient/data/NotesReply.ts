import { MatchScore, Note } from './Note';

export interface NotesReply {
  notes: MatchedNoteReply[];
}

export interface MatchedNoteReply {
  note: Note;
  matchScore: MatchScore | null;
}
