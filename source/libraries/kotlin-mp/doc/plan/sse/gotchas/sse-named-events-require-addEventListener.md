# SSE Named Events Require addEventListener (Not onmessage)

## Problem

Events sent with the SSE `event:` field (**named events**) do NOT trigger the `EventSource.onmessage` handler. They require explicit `addEventListener(eventName, ...)` calls.

When the server sends:
```
event: noteInFocus
id: 1
data: {...}
```

The browser's EventSource routes this to listeners registered with `addEventListener('noteInFocus', ...)`, NOT to `onmessage`.

## Symptom

Client connects to SSE stream, network shows events arriving, but event handlers never fire. Browser DevTools shows SSE messages but the application state doesn't update.

## Incorrect Code

```typescript
// WRONG: onmessage only fires for UNNAMED events (no 'event:' field)
eventSource.onmessage = (msg) => {
  const event = JSON.parse(msg.data);
  handleEvent(event); // Never called for named events!
};
```

## Correct Code

```typescript
// CORRECT: Use addEventListener for each named event type
eventSource.addEventListener('noteInFocus', (msg) => {
  const event = JSON.parse(msg.data);
  handleNoteInFocusEvent(event);
});

eventSource.addEventListener('error', (msg) => {
  const event = JSON.parse(msg.data);
  handleErrorEvent(event);
});

eventSource.addEventListener('connected', (msg) => {
  console.log('SSE stream subscription ready');
});
```

## Why Integration Tests Didn't Catch This

The Node.js integration test uses raw `http.request()` and manually parses the SSE byte stream, extracting `data:` lines directly. This bypasses the browser's EventSource routing entirely.

## References

- `SseFluxBuilder.kt` - Uses `.name(event.eventType)` to set the SSE event name
- `sseEventWiring.ts` - TypeScript client implementation
- [MDN EventSource](https://developer.mozilla.org/en-US/docs/Web/API/EventSource) - See "Listening for custom events"
