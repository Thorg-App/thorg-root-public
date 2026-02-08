/**
 * SSE stream identifiers for test event triggering.
 *
 * This matches the Kotlin SseStreamId enum values.
 */
export type SseStreamId = 'ThorgMainWebview' | 'ThorgExtHost';

/**
 * Request to trigger a test SSE event.
 *
 * Used for integration testing of SSE event delivery.
 */
export interface SseTriggerTestEventRequest {
  /** Which SSE stream to send the event to. */
  readonly streamId: SseStreamId;
  /** Payload to include in the test event. */
  readonly payload: string;
}
