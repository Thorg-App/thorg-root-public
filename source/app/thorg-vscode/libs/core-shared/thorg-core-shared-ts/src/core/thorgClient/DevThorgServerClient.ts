import { SseTriggerTestEventRequest, SseTriggerTestEventResponse } from './data';

/**
 * Development operations client for Thorg server.
 * Contains dev/test utilities that are not part of normal user workflows.
 *
 * Access via {@link ThorgServerClient.devClient}.
 */
export interface DevThorgServerClient {
  /**
   * Calls the benchmark turnaround endpoint to measure round-trip time.
   * The server returns a string of the specified character count.
   *
   * @param charCount - Number of characters to return
   * @returns The generated string from the server
   */
  benchmarkTurnaround(charCount: number): Promise<string>;

  /**
   * Triggers a test SSE event for integration testing.
   *
   * Bypasses normal business logic and directly broadcasts an SseIntegTestEvent
   * to the specified stream. Used for integration testing of SSE event delivery.
   *
   * @param request - The stream ID and payload for the test event
   * @returns Response with the generated event ID and echoed payload
   */
  triggerTestEvent(request: SseTriggerTestEventRequest): Promise<SseTriggerTestEventResponse>;
}
