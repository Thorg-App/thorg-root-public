# Architecture: Combined Logs Collection

## Overview

This feature provides a clean, KISS-aligned solution for collecting combined logs from multiple log files into a single file per date range. The design prioritizes simplicity, maintainability, and adherence to Thorg's existing patterns.

## Core Design Principles

### 1. **Separation of Concerns (SRP)**
Two distinct classes with single responsibilities:
- **LogFileFinder**: Identifies log files matching a date range
- **LogFileProcessor**: Filters and combines log entries from identified files

### 2. **PARETO Principle (80/20)**
- **NO sorting**: Avoid memory loading and complex sorting logic
- **Simple concatenation**: Just combine files in order (minimizes complexity)
- **Error resilience**: Partial success pattern (collect what we can, report errors)

### 3. **Be Classy**
- Use proper TypeScript classes with clean interfaces
- Branded types for type safety (FilePath, LogFileBaseName)
- Dependency injection through constructors

### 4. **Layer Separation**
Location: `thorg-core-ts/src/core/logging/combinedLogs/`
- Pure Node.js logic (no VSCode dependencies)
- Can be tested independently
- Can be called from any layer above

## High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                   CombinedLogsCollector                      │
│  (Orchestrator - coordinates finder + processor)            │
│  - Accepts: DateRangeUTC, log directories config           │
│  - Returns: CollectionResult (file path + metadata)        │
└─────────────────────────────────────────────────────────────┘
                          │
                          │ delegates to
                          │
          ┌───────────────┴────────────────┐
          │                                 │
          ▼                                 ▼
┌──────────────────────┐        ┌──────────────────────────┐
│   LogFileFinder      │        │  LogFileProcessor        │
│                      │        │                          │
│ - Scans directories  │        │ - Reads log files        │
│ - Matches date       │        │ - Filters by timestamp   │
│   patterns           │        │ - Writes combined output │
│ - Returns file paths │        │ - Error resilience       │
└──────────────────────┘        └──────────────────────────┘
```

## Key Design Decisions

### 1. **Date Range Representation**
Use built-in Date objects with UTC:
```typescript
export interface DateRangeUTC {
  readonly startMillis: number;  // UTC epoch millis (inclusive)
  readonly endMillis: number;    // UTC epoch millis (inclusive)
}
```

**Rationale**: 
- Simple, no external dependencies
- Millis are unambiguous and easy to compare
- UTC avoids timezone confusion
- Branded type for `UtcMillis` ensures type safety

### 2. **Log File Pattern**
Pattern: `<basename>.<YYYY_MM_DD>.log[.rotationSuffix]`

Examples:
- `app.2025_11_14.log`
- `app.2025_11_14.log.1`
- `app.2025_11_14.log.2`
- `server.2025_11_15.log`

**Rationale**: Matches existing Winston pattern from WinstonDailyRotatingFileSinkImpl.ts

### 3. **No Sorting**
Logs are combined in file discovery order, then line-by-line within files.

**Rationale**:
- **PARETO**: Sorting requires loading all logs into memory (memory issues for large files)
- **KISS**: Simple concatenation is robust and performant
- **Good enough**: Users can post-process if they need sorting

### 4. **Error Resilience**
Partial success pattern: If some files fail, continue with others and report errors.

```typescript
export interface CollectionResult {
  readonly outputFilePath: FilePath;
  readonly successCount: number;
  readonly errorCount: number;
  readonly errors: ReadonlyArray<CollectionError>;
}
```

**Rationale**: Better to get partial data than fail completely

### 5. **Configuration-Based Directories**
Accept log directories as constructor parameters, not hardcoded.

**Rationale**: 
- **Testability**: Easy to test with tmp directories
- **Flexibility**: Support different log locations (client/server)
- **SRP**: Class doesn't need to know about system paths

## Class Responsibilities

### CombinedLogsCollector (Orchestrator)
**Single Responsibility**: Coordinate the collection process

```typescript
class CombinedLogsCollector {
  constructor(
    private readonly logFileFinder: LogFileFinder,
    private readonly logFileProcessor: LogFileProcessor,
    private readonly out: Out
  )
  
  async collect(
    dateRange: DateRangeUTC,
    outputDirectory: IDirectory
  ): Promise<CollectionResult>
}
```

### LogFileFinder
**Single Responsibility**: Find log files matching date range

```typescript
class LogFileFinder {
  constructor(
    private readonly logDirectories: ReadonlyArray<IDirectory>,
    private readonly logFileBaseName: LogFileBaseName,
    private readonly out: Out
  )
  
  async findLogFiles(dateRange: DateRangeUTC): Promise<ReadonlyArray<FilePath>>
}
```

### LogFileProcessor
**Single Responsibility**: Filter and combine log entries

```typescript
class LogFileProcessor {
  constructor(
    private readonly out: Out
  )
  
  async processAndCombine(
    logFilePaths: ReadonlyArray<FilePath>,
    dateRange: DateRangeUTC,
    outputFilePath: FilePath
  ): Promise<ProcessingResult>
}
```

## Data Flow

1. **Input**: DateRangeUTC (start/end millis) + log directories config
2. **LogFileFinder**: Scans directories → returns matching file paths
3. **LogFileProcessor**: Reads files line-by-line → filters by timestamp → writes to output
4. **Output**: CollectionResult with output file path + metadata

## Error Handling Strategy

### Structured Errors
All errors extend `ThorgBaseError` with structured `Val` data:

```typescript
export class CombinedLogsError extends ThorgBaseError {
  constructor(opts: ThorgErrorOptions)
}
```

### Error Types
- **File not found**: Log warning, continue with other files
- **Invalid JSON**: Log error for specific line, continue with rest
- **No timestamp**: Log warning, skip line, continue
- **Write failure**: Throw error (critical failure)

### Logging Strategy
- Use `Out` interface with structured logging
- Never use console.log
- Use specific ValTypes (no generic STRING/NUMBER)
- Mark sensitive data appropriately

## Type Safety Features

### Branded Types
```typescript
type UtcMillis = Branded<number, 'UtcMillis'>;
type LogFileBaseName = Branded<string, 'LogFileBaseName'>;
```

### Discriminated Unions
For result types with success/error states

### Readonly Collections
All arrays returned as `ReadonlyArray<T>`

## Testing Strategy Summary

- **Unit tests**: Mock dependencies, test logic in isolation
- **Integration tests**: Real files, tmp directories, full workflows
- **GIVEN/WHEN/THEN**: Structured test organization
- **Edge cases**: Empty files, malformed JSON, missing timestamps
- **Error scenarios**: Partial failures, permission issues

## Non-Goals (Explicit Scope Limits)

### What We DON'T Do
1. **No sorting**: Users can post-process if needed
2. **No compression**: Output is plain text
3. **No encryption**: Security handled at storage layer
4. **No deduplication**: Assume logs are unique
5. **No format conversion**: Input and output are both JSON
6. **No server logs (initially)**: Client logs only until requirements clarified

## Future Extensibility Points

If needed later (YAGNI for now):
- Add sorting via optional parameter
- Support multiple log file basenames
- Add compression option
- Support different timestamp formats
- Add progress callbacks for large collections

## Alignment with Thorg Patterns

### Follows Existing Patterns
1. **File abstractions**: Uses Directory/FilePath/AsgardFile
2. **Error handling**: Extends ThorgBaseError with Val data
3. **Logging**: Uses Out interface with structured logging
4. **Testing**: Vitest with GIVEN/WHEN/THEN, tmp directories
5. **Factory pattern**: For complex object creation
6. **Dependency injection**: Through constructors

### Reuses Existing Code
- File I/O: `AsgardFile.readText()`, stream reading
- Directory operations: `Directory.resolve()`, `Directory.mkdirs()`
- Date parsing: Built-in Date.parse() for ISO8601
- Log structure: Existing LogEntry interface

## Dependencies

### Internal (thorg-core-ts)
- `thorg-core-shared-ts`: Out, Val, ValType, ThorgBaseError, Branded
- `core/file`: Directory, FilePath, AsgardFile, FileError
- `core/logging/data`: LogEntry (for understanding log structure)

### External (Node.js built-in)
- `fs/promises`: File system operations
- `path`: Path manipulation
- `readline`: Streaming line-by-line reading

### External (npm - none needed!)
- No new dependencies required

## Summary

This architecture provides a clean, maintainable solution that:
- ✅ Follows SRP with clear class boundaries
- ✅ Embraces PARETO (simple 80% solution)
- ✅ Uses KISS (no sorting, simple concatenation)
- ✅ Aligns with Thorg patterns (classes, branded types, structured errors)
- ✅ Testable (dependency injection, configuration-based)
- ✅ Error resilient (partial success pattern)
- ✅ Type-safe (branded types, readonly collections)
