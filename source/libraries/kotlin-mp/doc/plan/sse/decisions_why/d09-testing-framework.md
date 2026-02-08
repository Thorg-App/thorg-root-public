# D09: Testing with @MicronautTest + JUnit5

## Decision

Use `@MicronautTest` with JUnit5 for SSE controller tests.

## Rationale

1. **KISS**: Simpler integration with Micronaut's embedded server
2. **Aligned with existing tests**: Consistent with other thorgServer controller tests (e.g., `PingControllerIntegTest`)

## Test Types

| Test Type | Approach |
|-----------|----------|
| Content-type verification | Check `text/event-stream` header |
| Event count | Use `withTimeout` to prevent hangs |
| Event structure | Parse JSON, verify fields |
| Error handling | Test pre-stream (HTTP error) and in-stream (error event) |

## Important

**Never use blind delays in tests** (per deep memory). Use `withTimeout` or await mechanisms.

## Example

```kotlin
@MicronautTest
class MySseControllerIntegTest {
    @Inject
    lateinit var embeddedServer: EmbeddedServer

    @Test
    fun sseStreamReturnsCorrectContentType() {
        val url = "http://localhost:${embeddedServer.port}/api/v1/events"
        val response = sendSseRequest(url)

        response.headers()
            .firstValue("content-type")
            .orElse("")
            .shouldContain("text/event-stream")
    }
}
```
