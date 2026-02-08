# D05: Best-Effort Delivery

## Decision

Use `Sinks.many().multicast().directBestEffort()` for all events. No buffering.

## Rationale

1. **Single client**: VSCode extension is the only consumer — no competing subscribers
2. **Observability**: Actual failures (`FAIL_OVERFLOW`, etc.) logged as warnings; `FAIL_ZERO_SUBSCRIBER` silently ignored (expected at startup)
3. **Recovery path**: Client can request full state via HTTP if it suspects stale data
4. **Simplicity**: No buffering complexity, no memory concerns
5. **Upgrade path clear**: Can switch to buffered strategy later without breaking changes

## When Drops Occur

For localhost single-client, drops should be **rare**. If logs show frequent drops in production, revisit with buffering.

## EmitResult Values

`tryEmitNext()` returns `EmitResult` indicating success or failure:

| Result | Meaning | Logged? |
|--------|---------|---------|
| `OK` | Event delivered successfully | No |
| `FAIL_OVERFLOW` | Client can't keep up (backpressure) | Yes (WARN) |
| `FAIL_ZERO_SUBSCRIBER` | No subscribers connected | No (expected at startup) |
| `FAIL_CANCELLED` | Sink was cancelled | Yes (WARN) |
| `FAIL_TERMINATED` | Sink was terminated | Yes (WARN) |

## Sink Configuration Comparison

| Configuration | Use Case | Memory Behavior |
|---------------|----------|-----------------|
| `unicast()` | Single subscriber | Fixed |
| `multicast().directBestEffort()` | Multiple subscribers, no buffering | **Recommended** |
| `multicast().onBackpressureBuffer()` | Buffer for slow consumers | Risk of OOM |
| `replay()` | New subscribers get history | Configurable buffer |
