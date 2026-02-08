# PLANNER: Combined Logs Collection Implementation Plan

## Status: PLAN COMPLETE ✅

## Executive Summary

A comprehensive, production-ready implementation plan for collecting combined logs into a file per date range. The design prioritizes **PARETO** (simple 80% solution), **KISS** (no sorting, simple concatenation), and **SRP** (clean class boundaries).

## Key Design Decisions

### 1. **Two-Class Architecture**
- **LogFileFinder**: Identifies log files matching date pattern
- **LogFileProcessor**: Filters and combines log entries by timestamp
- **CombinedLogsCollector**: Orchestrates finder + processor

**Rationale**: Clear separation of concerns, testable in isolation

### 2. **NO Sorting** 
Logs combined in file discovery order, no memory loading.

**Rationale**: 
- PARETO: Simple solution delivers 80% value
- Avoids memory issues with large files
- Users can post-process if needed

### 3. **Streaming Processing**
Line-by-line reading using Node.js readline.

**Rationale**: Handles large files (100MB+) without memory issues

### 4. **Partial Success Pattern**
Continue on individual file/line errors, report at end.

**Rationale**: Better to get partial data than fail completely

### 5. **Configuration-Based**
Accept log directories as parameters (not hardcoded).

**Rationale**: Testability + flexibility for different environments

## Planning Documents

Detailed plans split into focused documents:

1. **[ARCHITECTURE.md](planning/ARCHITECTURE.md)** - High-level architecture, class responsibilities, design principles
2. **[FILE_FINDER_DESIGN.md](planning/FILE_FINDER_DESIGN.md)** - LogFileFinder detailed design with algorithms
3. **[FILE_PROCESSOR_DESIGN.md](planning/FILE_PROCESSOR_DESIGN.md)** - LogFileProcessor detailed design with streaming approach
4. **[TESTING_STRATEGY.md](planning/TESTING_STRATEGY.md)** - Comprehensive unit and integration test plan
5. **[IMPLEMENTATION_STEPS.md](planning/IMPLEMENTATION_STEPS.md)** - Ordered implementation tasks with estimates

## Implementation Location

```
thorg-core-ts/src/core/logging/combinedLogs/
├── CombinedLogsCollector.ts
├── CombinedLogsCollector.test.ts
├── CombinedLogsCollector.integtest.ts
├── CombinedLogsCollectorFactory.ts
├── LogFileFinder.ts
├── LogFileFinder.test.ts
├── LogFileFinder.integtest.ts
├── LogFileProcessor.ts
├── LogFileProcessor.test.ts
├── LogFileProcessor.integtest.ts
├── data/
│   ├── DateRangeUTC.ts
│   ├── ProcessingResult.ts
│   ├── CollectionResult.ts
│   ├── CombinedLogsError.ts
│   └── index.ts
├── index.ts
└── README.md
```

## Core Data Types

### DateRangeUTC
```typescript
export interface DateRangeUTC {
  readonly startMillis: UtcMillis;  // Inclusive
  readonly endMillis: UtcMillis;    // Inclusive
}
```

### CollectionResult
```typescript
export interface CollectionResult {
  readonly outputFilePath: FilePath;
  readonly successCount: number;
  readonly errorCount: number;
  readonly errors: ReadonlyArray<ProcessingError>;
}
```

## Log File Pattern

Pattern: `<basename>.<YYYY_MM_DD>.log[.rotationSuffix]`

Examples:
- `app.2025_11_14.log`
- `app.2025_11_14.log.1`
- `app.2025_11_14.log.2`

Matches existing Winston pattern from WinstonDailyRotatingFileSinkImpl.ts

## Output Format

Filename: `combined_logs_<startMillis>_<endMillis>.<UTC_DATE_COLLECTED>.log`

Example: `combined_logs_1731589800000_1731676200000.2025_11_15.log`

Content: NDJSON (newline-delimited JSON), one log entry per line

## Algorithm Overview

### LogFileFinder
1. Calculate date strings in range (e.g., ['2025_11_14', '2025_11_15'])
2. For each directory, scan for files matching pattern
3. Return all matching file paths

### LogFileProcessor
1. Initialize output file
2. For each input file:
   - Stream read line-by-line
   - Parse JSON
   - Check timestamp within range
   - If match, append to output
   - On error, log and continue
3. Return statistics and errors

### CombinedLogsCollector
1. Find log files (via LogFileFinder)
2. Generate output filename
3. Process and combine (via LogFileProcessor)
4. Return result

## Error Handling Strategy

### Non-Critical (Log and Continue)
- Directory not readable
- Individual file not readable
- Invalid JSON line
- Missing/invalid timestamp

### Critical (Throw)
- Invalid date range (end < start)
- Cannot write output file
- Output directory cannot be created

## Testing Approach

- **Unit tests**: Mocked dependencies, fast execution
- **Integration tests**: Real files in tmp directories
- **GIVEN/WHEN/THEN**: Structured test organization
- **Coverage target**: >80% line coverage

## Implementation Timeline

**Estimated**: 21-31 hours (3-4 working days)

Phases:
1. Foundation (2-3h) - Data types, errors
2. LogFileFinder (4-6h) - File discovery
3. LogFileProcessor (6-8h) - Streaming processing
4. CombinedLogsCollector (2-3h) - Orchestration
5. Factory & API (1-2h) - Public interface
6. Documentation (2-3h) - README, JSDoc
7. Testing & Polish (3-4h) - E2E tests, edge cases
8. Build & Verification (1-2h) - Final checks

## Dependencies

### Internal (thorg-core-ts)
- `thorg-core-shared-ts`: Out, Val, ValType, ThorgBaseError, Branded
- `core/file`: Directory, FilePath, AsgardFile
- `core/logging/sink`: LogFileBaseName

### External (Node.js built-in)
- `fs/promises`: File operations
- `readline`: Line-by-line reading
- `path`: Path manipulation

**No new npm dependencies required!**

## Alignment with Thorg Patterns

✅ **Be Classy**: Uses classes with clear interfaces
✅ **Branded Types**: UtcMillis, LogFileBaseName for type safety
✅ **Structured Errors**: Extends ThorgBaseError with Val data
✅ **Structured Logging**: Uses Out interface, no console.log
✅ **Dependency Injection**: Through constructors
✅ **Factory Pattern**: For complex object creation
✅ **Readonly Collections**: All arrays returned as ReadonlyArray<T>
✅ **Testing**: Vitest with GIVEN/WHEN/THEN, tmp directories

## Questions for Human (from Clarifier)

The clarifier identified several questions in CLARIFIER__PUBLIC.md. Key blocking items:

1. **Server log details** - Where stored, naming pattern, rotation?
2. **Client log location** - Exact path?
3. **Output format** - Add metadata? Sort entries?
4. **UTC_DATE_COLLECTED** - Format preference?
5. **Error handling** - Partial success acceptable?

**Current Plan**: Implementation can proceed with **client logs only** using configuration-based directories. Server logs can be added later when details are clarified.

## Risks & Mitigations

### Risk: Performance with Large Files
**Mitigation**: Streaming approach (readline) from start, early testing with large files

### Risk: Timezone Confusion
**Mitigation**: UTC everywhere, explicit UtcMillis branded type

### Risk: Unclear Server Log Requirements
**Mitigation**: Focus on client logs, mark server logs as TODO

## Non-Goals (Explicit Scope Limits)

❌ **No sorting**: Simple concatenation only
❌ **No compression**: Output is plain text
❌ **No deduplication**: Assume logs are unique
❌ **No format conversion**: Input and output both JSON
❌ **No server logs initially**: Until requirements clarified

## Next Steps for BUILDER

1. Read all planning documents in `planning/` directory
2. Start with Phase 1 (Foundation) from IMPLEMENTATION_STEPS.md
3. Implement bottom-up: data types → LogFileFinder → LogFileProcessor → orchestrator
4. Test each component before moving to next
5. Commit at each checkpoint
6. Run `./compile.sh` and `npm run test` before final completion

## Summary

This plan provides a **clean, maintainable, production-ready solution** that:
- Follows PARETO principle (simple 80% solution)
- Embraces KISS (no sorting, simple concatenation)
- Adheres to SRP (clear class boundaries)
- Aligns with Thorg patterns (classes, branded types, structured errors)
- Is fully testable (dependency injection, configuration-based)
- Handles errors gracefully (partial success pattern)
- Scales well (streaming for large files)

**Ready for implementation!** 🚀
