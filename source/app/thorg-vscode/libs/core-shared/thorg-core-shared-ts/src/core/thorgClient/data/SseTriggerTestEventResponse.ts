/**
 * Response from triggering a test SSE event.
 */
export interface SseTriggerTestEventResponse {
  /** The event ID that was generated for the triggered event. */
  readonly eventId: string;
  /** Echo of the payload that was sent. */
  readonly payload: string;
}
