# Requirements: JSON Formatted Logging in Tests

## Objective
Change log formatting in tests and console output from plain string to colored single-line JSON format.

## Scope
1. **Test output via `AsgardDescribeSpec`** - Change `AlmostDevNullOut` console output
2. **General console output** - Change `LogSinkSTDOUT` output
3. **Dump files** - Already JSON, no change needed

## Format Specifications

### Output Format
- **Style**: Single-line JSON (JSONL format)
- **Colors**: ANSI colors based on log level (like current plain format)
- **Structure**: Use existing `OutDataLine.toJson()` → `LogLine.toJson()`

### Example Output
```json
{"level":"info","message":"processing_order","values":[{"value":"12345","valType":"ORDER_ID"}],"timestamp":"2025-11-29T10:15:30.123Z",...}
```

With ANSI colors applied based on log level:
- ERROR: Red
- WARN: Orange/Yellow
- INFO: Default/White
- DEBUG: Gray
- etc.

## Implementation Requirements

1. Modify `AlmostDevNullOut.logImpl()` to use JSON formatter instead of `ConsoleOutUtils.formatMessage()`
2. Modify `LogSinkSTDOUT` to use JSON formatter instead of plain format
3. Apply ANSI color codes based on log level to the entire JSON line
4. Maintain existing color scheme from `ConsoleColors`
5. Ensure all tests still pass
6. Follow CLAUDE.md standards (DRY, SRP, no hacks)

## Non-Requirements
- Don't change dump file format (already JSON)
- Don't change pretty-printing (single-line only)
- Don't add JSON syntax highlighting (just color by level)
