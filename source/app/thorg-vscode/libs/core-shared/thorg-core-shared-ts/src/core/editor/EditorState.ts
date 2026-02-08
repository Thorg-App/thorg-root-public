import { Note } from '../thorgClient';
import { CommandId, NoteIdWithPath } from '../util';
import { DocNoteIdV2 } from '../userIO/outputToUser/data';

export interface EditorState {
  getPathOfCurrentFocusedNote(): string | null;
}

export interface ThorgAwareEditorState {
  getCurrentFocusedNoteIdOrNull(): Promise<NoteIdWithPath | null>;

  getCurrentFocusedNoteForCommandThatRequiresIt(commandId: CommandId, docNoteIdV2s: DocNoteIdV2[]): Promise<Note>;
}
