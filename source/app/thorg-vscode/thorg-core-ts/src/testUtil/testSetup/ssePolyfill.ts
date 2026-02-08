/**
 * Polyfill EventSource for Node.js environment.
 *
 * This enables the SSE client code in thorg-core-shared-ts to work in both
 * browser (native EventSource) and Node.js (polyfilled EventSource).
 *
 * The polyfill is set up globally before tests run, ensuring the same
 * code path is tested as what runs in production (browser webview).
 */
import { EventSource as EventSourcePolyfill } from 'eventsource';

// Polyfill global EventSource for Node.js
// The polyfill type is compatible at runtime but has minor TS type differences
// eslint-disable-next-line @typescript-eslint/no-explicit-any
(globalThis as any).EventSource = EventSourcePolyfill;
