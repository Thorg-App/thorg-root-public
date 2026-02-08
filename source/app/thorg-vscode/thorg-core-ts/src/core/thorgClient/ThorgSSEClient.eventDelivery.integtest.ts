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
import { waitForCondition } from '../../testUtil/async/waitForCondition';

/**
 * Integration test for SSE event delivery.
 *
 * Uses a dedicated test endpoint (/dev/sse-trigger-test-event) to trigger
 * SSE events with controlled payloads. This approach:
 * - Isolates SSE delivery from business logic
 * - Provides deterministic testing
 * - Verifies exact payload roundtrip
 */
describe('ThorgSSEClient.eventDelivery.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgSSEClient.eventDelivery.integtest');
  let client: ThorgServerClient;

  beforeAll(async () => {
    out.infoNoWaiting('Starting SSE integration test setup...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();
    out.infoNoWaiting('SSE integration test setup complete.');
  }, 30_000);

  describe('GIVEN SSE connection via client.sseClient', () => {
    it('WHEN triggering a test event THEN SSE event is received with correct payload', async () => {
      // GIVEN: Connect to SSE stream via ThorgServerClient
      const sseClient: ThorgSSEClient = client.sseClient;
      const receivedEvents: SseIntegTestEvent[] = [];
      let subscriptionReady = false;
      const testPayload = `test-payload-${Date.now()}`;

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
        await waitForCondition(() => subscriptionReady, { checkIntervalMs: 50, timeoutMs: 10000 });

        // WHEN: Trigger test event via devClient
        const triggerResponse = await client.devClient.triggerTestEvent({
          streamId: 'ThorgMainWebview',
          payload: testPayload,
        });
        expect(triggerResponse.payload).toBe(testPayload);

        // THEN: Wait for SSE event with matching payload
        await waitForCondition(() => receivedEvents.some((e) => e.payload === testPayload), {
          checkIntervalMs: 50,
          timeoutMs: 10000,
        });

        const receivedEvent = receivedEvents.find((e) => e.payload === testPayload);
        expect(receivedEvent).toBeDefined();
        expect(receivedEvent!.payload).toBe(testPayload);
        expect(receivedEvent!.eventType).toBe(SseEventTypeValues.SSE_INTEG_TEST_EVENT);
      } finally {
        connection.close();
      }
    }, 20_000);
  });
});
