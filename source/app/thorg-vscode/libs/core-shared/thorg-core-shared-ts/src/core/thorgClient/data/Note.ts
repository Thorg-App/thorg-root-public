import { NoteNameTruncationReplyAddOn } from '../reply';

export interface MatchScore {
  score: number;
  matchType: string;
}

export interface MatchedNotePreview {
  preview: NotePreview;
  matchScore: MatchScore | null;
}

/**
 * Mirror of Server note API reply
 * [NoteApiReply](thorg://notes/ljsf6jmzhuxcg074xi7d4pi)
 *
 * @AnchorPoint("anchor_point.wq9lymfHqNeXGHWQOvRAnLM5.E")
 *  */
export interface Note extends NoteNameTruncationReplyAddOn {
  id: string;
  vault: string;

  /** [Note Name](thorg://notes/0j9jbeegeekkgh3facwp5tq) */
  name: string;
  md: string;
  description: string | null;
  title: string;
  anchorPoint: string | null;
}

/**
 * Mirror of server API object: [NotePreviewApiReply](thorg://notes/mwt9oyu0n2wvfteoa1bq77s)
 * */
export interface NotePreview {
  id: string;
  vault: string;
  name: string;
  /**
   * Notice that this isn't nullable, if there are no parent ids an empty `[]` is
   * expected to be returned by the server.*/
  parentIds: string[];
  nameTruncated?: string;
  truncatedMarkdown: string;
  description: string | null;
  title: string;
}
