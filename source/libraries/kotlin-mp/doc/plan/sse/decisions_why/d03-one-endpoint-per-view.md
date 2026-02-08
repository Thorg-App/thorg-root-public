# D03: One Endpoint Per View

## Decision

Each webview/client type gets its **own dedicated SSE endpoint**.

## URL Structure

```
/vsc/sse/per-view/{view-name}    ← Per-view endpoints (one stream per view)
/vsc/sse/shared/{stream-name}    ← Future: shared streams if needed
```

## Initial Endpoints

| Stream ID | Purpose | Use Cases |
|-----------|---------|-----------|
| `ThorgMainWebview` | Main Thorg view | Note focus, tree updates |
| `ThorgExtHost` | VSCode extension host | Note focus sync |

## Rationale

1. **Self-documenting**: Looking at Kotlin code shows exactly what that view receives
2. **SRP**: Each endpoint has one responsibility
3. **No client-side filtering**: Client receives only relevant events
4. **Easy extension**: Adding new view = new controller (no touching existing code)
5. **Easy debugging**: "What does editor-view receive?" → look at `EditorViewSseController`

## Implementation Pattern

```kotlin
@Controller("/vsc/sse/per-view/thorg-main-webview")
class ThorgMainWebviewSseController(...) {
    @Get(produces = [MediaType.TEXT_EVENT_STREAM])
    fun stream(request: HttpRequest<*>): Flux<Event<WebviewEvent>> { ... }
}
```

Future endpoints (add as needed): Preview panel, Health panel, etc.
