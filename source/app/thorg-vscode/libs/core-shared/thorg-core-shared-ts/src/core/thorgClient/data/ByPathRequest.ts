import { NoteNameTruncationRequestAddOn } from '../request';

export interface ByPathRequest extends NoteNameTruncationRequestAddOn {
  notePath: string;
}
