# SSE Implementation Plan for thorg-server

## Overview

Add production-ready Server-Sent Events (SSE) endpoints to thorg-server using **Reactor Flux**. SSE provides server-to-client streaming for real-time updates without WebSocket complexity.

## Use Cases

| Event Type | Description |
|------------|-------------|
| **Note in focus** | Which note the user is currently viewing |
| **Markdown changes** | Real-time content updates to notes |
| **Cross-note health** | Link validity, broken references |

## Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                        thorg-server                                  │
│                                                                      │
│  /vsc/sse/per-view/thorg-main-webview → WebviewEvents (note focus, etc.)│
│  /vsc/sse/per-view/thorg-ext-host     → ExtHostEvents (note focus sync) │
│                                                                      │
└─────────────────────────────────────────────────────────────────────┘
              │                             │
              ▼                             ▼
     ┌────────────────┐           ┌─────────────────┐
     │  Main Webview  │           │ VSCode Ext Host │
     └────────────────┘           └─────────────────┘
```

## Key Design Decisions

| Decision | Choice | Details |
|----------|--------|---------|
| Reactive Type | Reactor Flux | [d01-reactor-flux-not-kotlin-flow](decisions_why/d01-reactor-flux-not-kotlin-flow.md) |
| Protocol | SSE over WebSocket | [d02-sse-over-websocket](decisions_why/d02-sse-over-websocket.md) |
| Endpoint Architecture | One per view | [d03-one-endpoint-per-view](decisions_why/d03-one-endpoint-per-view.md) |
| Event Routing | Subscribe to existing events | [d04-event-routing-strategy](decisions_why/d04-event-routing-strategy.md) |
| Backpressure | Best-effort delivery | [d05-best-effort-delivery](decisions_why/d05-best-effort-delivery.md) |
| Graceful Shutdown | Integrate existing endpoint | [d06-graceful-shutdown](decisions_why/d06-graceful-shutdown.md) |
| Security | Existing CORS sufficient | [d07-security-cors](decisions_why/d07-security-cors.md) |
| Observability | Logging only (no metrics) | [d08-observability-logging](decisions_why/d08-observability-logging.md) |
| Testing | @MicronautTest + JUnit5 | [d09-testing-framework](decisions_why/d09-testing-framework.md) |

## Implementation Phases

| Phase | Focus | Document |
|-------|-------|----------|
| 1 | Core Infrastructure | [01-core-infrastructure](phases/todo/01-core-infrastructure.md) |
| 2 | Event Type Design | [02-event-type-design](phases/todo/02-event-type-design.md) |
| 3 | Server Controllers | [03-server-controllers](phases/todo/03-server-controllers.md) |
| 4 | Event Broadcasting & Connection Management | [04-event-broadcasting](phases/todo/04-event-broadcasting.md) |
| 5 | Error Handling & Logging | [05-error-handling-logging](phases/todo/05-error-handling-logging.md) |
| 6 | TypeScript Client | [06-typescript-client](phases/todo-2nd-batch/06-typescript-client.md) |
| 7 | Testing & Production | [07-testing-production](phases/todo-2nd-batch/07-testing-production.md) |

## Data Flow

```
1. Client connects with GET request
   ↓
2. RequestIdFilter generates correlation ID
   ↓
3. Controller validates request (throws if invalid → GlobalExceptionHandler)
   ↓
4. Returns Flux<Event<T>> with text/event-stream content-type
   ↓
5. Events stream: data events, heartbeat comments, error events
   ↓
6. Client processes events; auto-reconnects on failure with Last-Event-ID
```

## Future Work

- **Event Replay**: `Last-Event-ID` replay deferred. See [follow-up/replay-addition.md](follow-up/replay-addition.md)

## References

- [Micronaut Reactor Guide](https://micronaut-projects.github.io/micronaut-reactor/latest/guide/)
- [Micronaut SSE Practical Guide](https://blog.poespas.me/posts/2025/02/13/micronaut-web-sockets-server-sent-events-practical-guide/)
- [SSE System Design (AlgoMaster)](https://algomaster.io/learn/system-design/server-sent-events)
