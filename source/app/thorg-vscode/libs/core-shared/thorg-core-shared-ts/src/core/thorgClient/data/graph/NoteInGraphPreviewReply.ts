/**
 * TypeScript mirror of server-side NoteInGraphPreviewReply.
 * API reply representation of note preview for graph visualization.
 *
 * Maps to: com.thorg.thorg.serverInterface.data.reply.graph.NoteInGraphPreviewReply
 */
export interface NoteInGraphPreviewReply {
  /** The unique identifier of the note */
  id: string;

  /** The title of the note */
  title: string;
}
