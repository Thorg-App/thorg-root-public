/**
 * Response for note ID operations that may return null.
 * Corresponds to NoteIdNullableApiReply from the server.
 */
export interface NoteIdNullableResponse {
  /** The note ID, or null if no note was found */
  readonly id: string | null;
  /** Reason for the result (null or empty string if successful, error message if id is null) */
  readonly reason: string | null;
}
