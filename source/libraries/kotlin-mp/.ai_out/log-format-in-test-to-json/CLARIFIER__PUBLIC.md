# Clarifying Questions: Log Format in Test to JSON

## Current State Analysis

I've explored the codebase and found the following:

### Current Test Log Format (Plain String)
Tests using `AsgardDescribeSpec` currently log to console using `ConsoleOutUtils.formatMessage()` which produces:
```
[elapsed=123ms][thread-info][ClassName][LOG_LEVEL][timestamp] message {key1: value1, key2: value2}
```

Example:
```
[elapsed=5234ms][DefaultDispatcher-worker-1][TestClass][INFO][2025-11-29T10:15:30.123] processing_order {orderId: 12345}
```

### Production Log Format (JSON)
Production logs are written to files via `SimpleFileJsonSink` using `OutDataLine.toJson()` which produces structured JSON via the `LogLine` class:
```json
{
  "level": "info",
  "log_level": "info",
  "clazz": "com.example.OrderProcessor",
  "message": "processing_order",
  "values": [{"value": "12345", "valType": "ORDER_ID", "label": null}],
  "sequenceNum": 42,
  "timestamp": "2025-11-29T10:15:30.123Z",
  "origin": "server",
  "reqId": null,
  "thread": {"name": "DefaultDispatcher-worker-1", "id": 123}
}
```

### Current Test Infrastructure
- `TestOutManagerStatic` creates an `AlmostDevNullOutFactory`
- This factory uses `OutLinesAccumulator` to collect `OutDataLine` objects
- When tests fail, it already dumps logs to JSONL files using `OutDataLine.toJson()`
- Console output during tests uses `ConsoleOutUtils.formatMessage()` for plain string format

## Questions for Human

#QUESTION_FOR_HUMAN: **Where should the JSON format be used?**

Currently I see two places where logs are output during tests:

1. **Console output during test execution** - Currently uses plain string format via `ConsoleOutUtils.formatMessage()` in `AlmostDevNullOut`
2. **Dump files when tests fail** - Already uses JSON format via `OutDataLine.toJson()`

Which one(s) should be changed to JSON format?
- A) Console output during test execution only
- B) Both console output and dump files (dump files already are JSON)
- C) Something else

#QUESTION_FOR_HUMAN: **Should JSON logs to console be single-line or pretty-printed?**

If we're outputting JSON to console during tests:
- **Single-line JSON** (like JSONL in files): `{"level":"info","message":"test",...}\n`
- **Pretty-printed JSON** (easier to read in console):
```json
{
  "level": "info",
  "message": "test",
  ...
}
```

Which format do you prefer for console output?

#QUESTION_FOR_HUMAN: **Should we keep the colored output for console logs?**

The current plain string format uses ANSI colors (red for errors, orange for warnings, etc.). This is helpful for quickly spotting issues in console output.

If we switch to JSON in console, should we:
- A) Keep ANSI colors (color the entire JSON line based on log level)
- B) Remove colors (pure JSON output)
- C) Use a hybrid approach (JSON with syntax highlighting)

#QUESTION_FOR_HUMAN: **Scope of change**

The change affects `AlmostDevNullOut` which is used by `AsgardDescribeSpec`. Should this also affect:
- `LogSinkSTDOUT` (general console output, not just tests)?
- Other console sinks?
- Or is this change **only** for test output via `AsgardDescribeSpec`?

## Implementation Notes

**Good news**: The JSON formatting capability already exists via `OutDataLine.toJson()` which delegates to `LogLine.toJson()`. We just need to decide where to use it instead of `ConsoleOutUtils.formatMessage()`.

The change would likely be minimal - just swapping the formatter in `AlmostDevNullOut.logImpl()` or making it configurable.
