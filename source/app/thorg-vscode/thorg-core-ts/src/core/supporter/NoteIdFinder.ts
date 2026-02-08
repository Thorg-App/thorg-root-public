import { NoteIdFindResult } from './data/NoteIdFindResult';

/** Responsible for finding note ids. */
export interface NoteIdFinder {
  /** If null is passed in we will return null id in response. */
  getNoteIdOrNullForPath(notePath: string | null): Promise<NoteIdFindResult>;
}
