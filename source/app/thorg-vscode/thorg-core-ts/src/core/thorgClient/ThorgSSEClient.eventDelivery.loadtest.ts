// MUST be first import - polyfills EventSource for Node.js
import '../../testUtil/testSetup/ssePolyfill';

import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import {
  ThorgServerClient,
  ThorgSSEClient,
  SseEventTypeValues,
  SseIntegTestEvent,
  SseConnection,
} from '@thorg/core-shared';
import { BenchMarker } from '../util/dev/Benchmarker/Benchmarker';
import { waitForCondition } from '../../testUtil/async/waitForCondition';

const PAYLOAD_SIZE_CHARS = 50_000;
const P90_THRESHOLD_MILLIS = 30n;
const P90_THRESHOLD_NANOS = P90_THRESHOLD_MILLIS * 1_000_000n;
const BENCHMARK_ITERATIONS = 50;

/**
 * Generates a large payload with a unique timestamp prefix.
 * Total size is exactly PAYLOAD_SIZE_CHARS characters.
 *
 * @param timestamp - Unique timestamp to prefix the payload
 * @returns A string of exactly PAYLOAD_SIZE_CHARS characters
 */
function generateLargePayload(timestamp: number): string {
  const prefix = `${timestamp}-`;
  const paddingLength = PAYLOAD_SIZE_CHARS - prefix.length;
  return prefix + 'x'.repeat(paddingLength);
}

/**
 * Load test for SSE event delivery with large payloads.
 *
 * Validates that P90 roundtrip latency for 50K character payloads
 * remains under 100ms across 100 iterations.
 *
 * @AnchorPoint("anchor_point.Ro12shgKaXHogHnVCFFHGUzs.E")
 */
describe('ThorgSSEClient.eventDelivery.loadtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgSSEClient.eventDelivery.loadtest');
  let client: ThorgServerClient;

  beforeAll(async () => {
    out.infoNoWaiting('Starting SSE load test setup...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();
    out.infoNoWaiting('SSE load test setup complete.');
  }, 30_000);

  describe('GIVEN SSE connection with large payload', () => {
    it(`WHEN triggering [${BENCHMARK_ITERATIONS}] events with [${PAYLOAD_SIZE_CHARS}] chars THEN P90 roundtrip < [${P90_THRESHOLD_MILLIS}ms]`, async () => {
      // GIVEN: Connect to SSE stream
      const sseClient: ThorgSSEClient = client.sseClient;
      const receivedEvents: SseIntegTestEvent[] = [];
      let subscriptionReady = false;

      const connection: SseConnection = sseClient.connectToMainWebviewStream(
        {
          [SseEventTypeValues.SSE_INTEG_TEST_EVENT]: (event: SseIntegTestEvent) => {
            receivedEvents.push(event);
          },
        },
        {
          onConnected: () => {
            subscriptionReady = true;
          },
        }
      );

      try {
        // Wait for subscription to be ready
        await waitForCondition(() => subscriptionReady, {checkIntervalMs: 50, timeoutMs: 10_000});

        // Verify payload size
        const samplePayload = generateLargePayload(Date.now());
        expect(samplePayload.length).toBe(PAYLOAD_SIZE_CHARS);

        // WHEN: Run benchmark with 100 iterations
        const result = await BenchMarker.benchmarkAsync(
          async () => {
            const timestamp = Date.now();
            const payload = generateLargePayload(timestamp);

            // Trigger test event
            await client.devClient.triggerTestEvent({
              streamId: 'ThorgMainWebview',
              payload,
            });

            // Wait for SSE event with matching payload
            await waitForCondition(() => receivedEvents.some((e) => e.payload === payload), {
              checkIntervalMs: 1,
              timeoutMs: 5_000,
            });

            // Drop all events after
            let event = receivedEvents.pop();
            if (event?.payload !== payload) {
              throw new Error(`Received event payload does not match sent payload. Event=[${JSON.stringify(event)}], PayloadPrefix=[${payload.substring(0, 20)}]`);
            }
          },
          'SSE 50K payload roundtrip',
          {
            iterations: BENCHMARK_ITERATIONS,
            logProgress: true,
          }
        );

        // THEN: Print results and assert P90 < threshold
        result.printFormattedTable();

        const p90 = result.getPercentileValue(90);
        expect(p90).not.toBeNull();

        // Assert with descriptive context for CI debugging
        if (p90! >= P90_THRESHOLD_NANOS) {
          throw new Error(`P90 latency [${p90}]ns exceeded threshold [${P90_THRESHOLD_NANOS}]ns ([${P90_THRESHOLD_MILLIS}]ms)`);
        }
        expect(p90!).toBeLessThan(P90_THRESHOLD_NANOS);
      } finally {
        connection.close();
      }
    }, 120_000);
  });
});
