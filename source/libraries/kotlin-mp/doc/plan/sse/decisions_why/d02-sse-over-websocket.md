# D02: SSE Over WebSocket

## Decision

Use **Server-Sent Events (SSE)** instead of WebSockets for server-to-client streaming.

## Comparison

| Aspect | SSE | WebSocket | For thorg |
|--------|-----|-----------|-----------|
| Direction | Server → Client | Bidirectional | SSE sufficient for most use cases |
| Reconnection | Automatic (browser) | Manual | SSE simpler |
| Protocol | HTTP | Upgrade to WS | SSE works with HTTP infrastructure |
| Event Resume | `Last-Event-ID` header | Not built-in | SSE has resilience advantage |

## Rationale

1. **Unidirectional is sufficient**: thorg needs server→client push for note focus, markdown changes, etc.
2. **Built-in reconnection**: EventSource API auto-reconnects with `Last-Event-ID`
3. **HTTP compatible**: Works through proxies without special configuration
4. **Simpler**: No connection upgrade, no ping/pong framing

## When to Use WebSocket

Only when **bidirectional** communication is required (e.g., collaborative editing with cursors).
