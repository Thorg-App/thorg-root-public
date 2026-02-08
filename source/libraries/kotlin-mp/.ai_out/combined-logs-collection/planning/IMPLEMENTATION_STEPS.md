# Implementation Steps: Combined Logs Collection

## Overview

Ordered implementation tasks for building the combined logs collection feature. Each step is designed to be independently testable and follows a bottom-up approach.

## Prerequisites

Before starting implementation:
1. ✅ Read CLARIFIER__PUBLIC.md for resolved requirements
2. ✅ Review all planning documents (ARCHITECTURE, FILE_FINDER_DESIGN, etc.)
3. ✅ Understand existing Thorg patterns (errors, logging, file I/O)

## Phase 1: Foundation (Data Types & Errors)

### Step 1.1: Create Data Type Definitions
**File**: `thorg-core-ts/src/core/logging/combinedLogs/data/DateRangeUTC.ts`

```typescript
import { Branded } from 'thorg-core-shared-ts';

/**
 * Branded type for UTC milliseconds since epoch.
 */
export type UtcMillis = Branded<number, 'UtcMillis'>;

/**
 * Helper to create UtcMillis safely.
 */
export function utcMillis(value: number): UtcMillis {
  return value as UtcMillis;
}

/**
 * UTC date range with millisecond precision.
 * Both start and end are INCLUSIVE.
 */
export interface DateRangeUTC {
  readonly startMillis: UtcMillis;
  readonly endMillis: UtcMillis;
}

/**
 * Validates that a date range is valid (end >= start).
 */
export function isValidDateRange(range: DateRangeUTC): boolean {
  return range.endMillis >= range.startMillis;
}
```

**Testing**: Unit test for validation logic

---

### Step 1.2: Create Error Types
**File**: `thorg-core-ts/src/core/logging/combinedLogs/data/CombinedLogsError.ts`

```typescript
import { ThorgBaseError, ThorgErrorOptions } from 'thorg-core-shared-ts';

/**
 * Error thrown during combined logs collection.
 */
export class CombinedLogsError extends ThorgBaseError {
  constructor(opts: ThorgErrorOptions) {
    super(opts);
    this.name = CombinedLogsError.name;
    Object.setPrototypeOf(this, CombinedLogsError.prototype);
  }
}
```

**Testing**: Basic instantiation test

---

### Step 1.3: Create Result Types
**File**: `thorg-core-ts/src/core/logging/combinedLogs/data/ProcessingResult.ts`

```typescript
import { FilePath } from '../../../file/path/FilePath';

export enum ProcessingErrorType {
  FILE_READ_ERROR = 'file-read-error',
  JSON_PARSE_ERROR = 'json-parse-error',
  MISSING_TIMESTAMP = 'missing-timestamp',
  INVALID_TIMESTAMP = 'invalid-timestamp',
}

export interface ProcessingError {
  readonly filePath: FilePath;
  readonly lineNumber: number | undefined;
  readonly errorType: ProcessingErrorType;
  readonly message: string;
}

export interface ProcessingResult {
  readonly entriesWritten: number;
  readonly filesProcessed: number;
  readonly filesFailed: number;
  readonly linesSkipped: number;
  readonly errors: ReadonlyArray<ProcessingError>;
}
```

**Testing**: None needed (pure data types)

---

### Step 1.4: Create Collection Result Types
**File**: `thorg-core-ts/src/core/logging/combinedLogs/data/CollectionResult.ts`

```typescript
import { FilePath } from '../../../file/path/FilePath';
import { ProcessingError } from './ProcessingResult';

export interface CollectionResult {
  readonly outputFilePath: FilePath;
  readonly successCount: number;
  readonly errorCount: number;
  readonly errors: ReadonlyArray<ProcessingError>;
}
```

**Testing**: None needed (pure data types)

---

### Step 1.5: Create Barrel Export
**File**: `thorg-core-ts/src/core/logging/combinedLogs/data/index.ts`

```typescript
export * from './DateRangeUTC';
export * from './CombinedLogsError';
export * from './ProcessingResult';
export * from './CollectionResult';
```

**Testing**: Verify imports work

---

**Checkpoint 1**: All data types defined and tested. Commit.

---

## Phase 2: LogFileFinder Implementation

### Step 2.1: Create LogFileFinder Class Skeleton
**File**: `thorg-core-ts/src/core/logging/combinedLogs/LogFileFinder.ts`

```typescript
import { IDirectory } from '../../file/directory/Directory';
import { FilePath } from '../../file/path/FilePath';
import { LogFileBaseName } from '../sink/LogFileBaseName';
import { Out } from 'thorg-core-shared-ts';
import { DateRangeUTC } from './data/DateRangeUTC';

export class LogFileFinder {
  constructor(
    private readonly logDirectories: ReadonlyArray<IDirectory>,
    private readonly logFileBaseName: LogFileBaseName,
    private readonly out: Out
  ) {}

  async findLogFiles(dateRange: DateRangeUTC): Promise<ReadonlyArray<FilePath>> {
    // TODO: Implement
    return [];
  }
}
```

**Testing**: Basic instantiation test

---

### Step 2.2: Implement Date String Calculation
Add private method to `LogFileFinder`:

```typescript
private calculateDateStringsInRange(dateRange: DateRangeUTC): string[] {
  // See FILE_FINDER_DESIGN.md for implementation
}
```

**Testing**: Unit test with various date ranges

---

### Step 2.3: Implement Pattern Matching
Add private method to `LogFileFinder`:

```typescript
private matchesLogFilePattern(
  filename: string,
  dateStrings: string[]
): boolean {
  // See FILE_FINDER_DESIGN.md for implementation
}
```

**Testing**: Unit test with various filenames

---

### Step 2.4: Implement Directory Scanning
Add private method to `LogFileFinder`:

```typescript
private async scanDirectoryForLogFiles(
  directory: IDirectory,
  dateStrings: string[]
): Promise<FilePath[]> {
  // See FILE_FINDER_DESIGN.md for implementation
}
```

**Testing**: Integration test with tmp directory

---

### Step 2.5: Implement Main findLogFiles Method
Complete the implementation:

```typescript
async findLogFiles(dateRange: DateRangeUTC): Promise<ReadonlyArray<FilePath>> {
  // See FILE_FINDER_DESIGN.md for complete implementation
}
```

**Testing**: 
- Unit tests with mocked fs
- Integration tests with real tmp directories

---

**Checkpoint 2**: LogFileFinder fully implemented and tested. Commit.

---

## Phase 3: LogFileProcessor Implementation

### Step 3.1: Create LogFileProcessor Class Skeleton
**File**: `thorg-core-ts/src/core/logging/combinedLogs/LogFileProcessor.ts`

```typescript
import { FilePath } from '../../file/path/FilePath';
import { Out } from 'thorg-core-shared-ts';
import { DateRangeUTC } from './data/DateRangeUTC';
import { ProcessingResult } from './data/ProcessingResult';

export class LogFileProcessor {
  constructor(
    private readonly out: Out
  ) {}

  async processAndCombine(
    logFilePaths: ReadonlyArray<FilePath>,
    dateRange: DateRangeUTC,
    outputFilePath: FilePath
  ): Promise<ProcessingResult> {
    // TODO: Implement
    return {
      entriesWritten: 0,
      filesProcessed: 0,
      filesFailed: 0,
      linesSkipped: 0,
      errors: []
    };
  }
}
```

**Testing**: Basic instantiation test

---

### Step 3.2: Implement Timestamp Parsing
Add private method:

```typescript
private parseTimestamp(timestamp: string): UtcMillis | undefined {
  // See FILE_PROCESSOR_DESIGN.md for implementation
}
```

**Testing**: Unit test with various timestamp formats

---

### Step 3.3: Implement Output File Initialization
Add private method:

```typescript
private async initializeOutputFile(outputFilePath: FilePath): Promise<void> {
  // See FILE_PROCESSOR_DESIGN.md for implementation
}
```

**Testing**: Integration test verifying file creation

---

### Step 3.4: Implement Line Processing
Add private method:

```typescript
private async processLine(
  line: string,
  lineNumber: number,
  logFilePath: FilePath,
  dateRange: DateRangeUTC,
  outputFile: AsgardFile
): Promise<LineProcessingResult> {
  // See FILE_PROCESSOR_DESIGN.md for implementation
}
```

**Testing**: Unit test with various line content

---

### Step 3.5: Implement File Processing
Add private method:

```typescript
private async processFile(
  logFilePath: FilePath,
  dateRange: DateRangeUTC,
  outputFilePath: FilePath
): Promise<FileProcessingResult> {
  // See FILE_PROCESSOR_DESIGN.md for implementation
}
```

**Testing**: Integration test with sample log files

---

### Step 3.6: Implement Main processAndCombine Method
Complete the implementation:

```typescript
async processAndCombine(
  logFilePaths: ReadonlyArray<FilePath>,
  dateRange: DateRangeUTC,
  outputFilePath: FilePath
): Promise<ProcessingResult> {
  // See FILE_PROCESSOR_DESIGN.md for complete implementation
}
```

**Testing**:
- Unit tests with mocked file I/O
- Integration tests with real files
- Large file test (100K+ entries)

---

**Checkpoint 3**: LogFileProcessor fully implemented and tested. Commit.

---

## Phase 4: CombinedLogsCollector (Orchestrator)

### Step 4.1: Create CombinedLogsCollector Class
**File**: `thorg-core-ts/src/core/logging/combinedLogs/CombinedLogsCollector.ts`

```typescript
import { IDirectory } from '../../file/directory/Directory';
import { Out } from 'thorg-core-shared-ts';
import { DateRangeUTC } from './data/DateRangeUTC';
import { CollectionResult } from './data/CollectionResult';
import { LogFileFinder } from './LogFileFinder';
import { LogFileProcessor } from './LogFileProcessor';

export class CombinedLogsCollector {
  constructor(
    private readonly logFileFinder: LogFileFinder,
    private readonly logFileProcessor: LogFileProcessor,
    private readonly out: Out
  ) {}

  async collect(
    dateRange: DateRangeUTC,
    outputDirectory: IDirectory
  ): Promise<CollectionResult> {
    // TODO: Implement orchestration
  }
}
```

---

### Step 4.2: Implement Output Filename Generation
Add private method:

```typescript
private generateOutputFileName(dateRange: DateRangeUTC): string {
  const collectionDate = new Date();
  const year = collectionDate.getUTCFullYear();
  const month = String(collectionDate.getUTCMonth() + 1).padStart(2, '0');
  const day = String(collectionDate.getUTCDate()).padStart(2, '0');
  const dateCollected = `${year}_${month}_${day}`;
  
  return `combined_logs_${dateRange.startMillis}_${dateRange.endMillis}.${dateCollected}.log`;
}
```

**Testing**: Unit test with various date ranges

---

### Step 4.3: Implement Main collect Method
Complete the implementation:

```typescript
async collect(
  dateRange: DateRangeUTC,
  outputDirectory: IDirectory
): Promise<CollectionResult> {
  this.out.info('Starting combined logs collection', [
    new Val(dateRange.startMillis, ValType.UTC_MILLIS, 'start-millis'),
    new Val(dateRange.endMillis, ValType.UTC_MILLIS, 'end-millis')
  ]);
  
  // 1. Find log files
  const logFiles = await this.logFileFinder.findLogFiles(dateRange);
  
  if (logFiles.length === 0) {
    this.out.warn('No log files found for date range', []);
  }
  
  // 2. Generate output filename
  const outputFileName = this.generateOutputFileName(dateRange);
  const outputFilePath = outputDirectory.resolve(outputFileName);
  
  // 3. Process and combine
  const processingResult = await this.logFileProcessor.processAndCombine(
    logFiles,
    dateRange,
    outputFilePath
  );
  
  // 4. Build result
  const result: CollectionResult = {
    outputFilePath,
    successCount: processingResult.entriesWritten,
    errorCount: processingResult.linesSkipped + processingResult.filesFailed,
    errors: processingResult.errors
  };
  
  this.out.info('Completed combined logs collection', [
    new Val(result.successCount, ValType.COUNT, 'success-count'),
    new Val(result.errorCount, ValType.COUNT, 'error-count'),
    new Val(outputFilePath.path, ValType.FILE_PATH, 'output-file')
  ]);
  
  return result;
}
```

**Testing**: Integration test (end-to-end)

---

**Checkpoint 4**: CombinedLogsCollector fully implemented and tested. Commit.

---

## Phase 5: Factory & Public API

### Step 5.1: Create Factory Class
**File**: `thorg-core-ts/src/core/logging/combinedLogs/CombinedLogsCollectorFactory.ts`

```typescript
import { IDirectory } from '../../file/directory/Directory';
import { LogFileBaseName } from '../sink/LogFileBaseName';
import { Out } from 'thorg-core-shared-ts';
import { CombinedLogsCollector } from './CombinedLogsCollector';
import { LogFileFinder } from './LogFileFinder';
import { LogFileProcessor } from './LogFileProcessor';

export class CombinedLogsCollectorFactory {
  static create(
    logDirectories: ReadonlyArray<IDirectory>,
    logFileBaseName: LogFileBaseName,
    out: Out
  ): CombinedLogsCollector {
    const finder = new LogFileFinder(logDirectories, logFileBaseName, out);
    const processor = new LogFileProcessor(out);
    
    return new CombinedLogsCollector(finder, processor, out);
  }
}
```

**Testing**: Unit test verifying factory creates instances

---

### Step 5.2: Create Barrel Export (Public API)
**File**: `thorg-core-ts/src/core/logging/combinedLogs/index.ts`

```typescript
// Main classes
export { CombinedLogsCollector } from './CombinedLogsCollector';
export { CombinedLogsCollectorFactory } from './CombinedLogsCollectorFactory';
export { LogFileFinder } from './LogFileFinder';
export { LogFileProcessor } from './LogFileProcessor';

// Data types
export * from './data';
```

**Testing**: Verify imports work from external modules

---

**Checkpoint 5**: Factory and public API complete. Commit.

---

## Phase 6: Integration & Documentation

### Step 6.1: Add ValType Definitions
**File**: `thorg-core-shared-ts/src/core/logging/data/ValType.ts`

Add new ValTypes:
```typescript
export enum ValType {
  // ... existing types ...
  UTC_MILLIS = 'utc-millis',
  LOG_FILE_BASE_NAME = 'log-file-base-name',
  DATE_STRING_YYYY_MM_DD = 'date-string-yyyy-mm-dd',
  LOG_ENTRY_COUNT = 'log-entry-count',
  LINE_NUMBER = 'line-number',
}
```

**Testing**: Verify enum compiles

---

### Step 6.2: Update Main Logging Index
**File**: `thorg-core-ts/src/core/logging/index.ts`

Add export:
```typescript
export * from './combinedLogs';
```

**Testing**: Verify imports work

---

### Step 6.3: Write README
**File**: `thorg-core-ts/src/core/logging/combinedLogs/README.md`

Document:
- Purpose and use cases
- Quick start example
- API reference
- Configuration options
- Error handling
- Performance considerations

---

### Step 6.4: Add JSDoc Comments
Ensure all public classes and methods have comprehensive JSDoc comments with:
- Description
- @param tags
- @returns tags
- @throws tags
- @example usage

---

**Checkpoint 6**: Documentation complete. Commit.

---

## Phase 7: End-to-End Testing & Polish

### Step 7.1: Create Comprehensive E2E Test
**File**: `thorg-core-ts/src/core/logging/combinedLogs/CombinedLogsCollector.e2e.integtest.ts`

Test realistic scenario:
- Multiple log files across date range
- Mix of rotated files
- Some malformed entries
- Verify complete workflow

---

### Step 7.2: Performance Testing
Add performance tests:
- Large file (100K+ entries)
- Many files (100+ files)
- Memory usage verification

---

### Step 7.3: Error Scenario Testing
Add tests for edge cases:
- All files fail
- Output directory not writable
- Invalid date range
- Empty files

---

### Step 7.4: Code Review Checklist
- ✅ All methods have unit tests
- ✅ Integration tests cover happy paths
- ✅ Error handling is comprehensive
- ✅ Logging uses structured Out interface
- ✅ No console.log statements
- ✅ Branded types used appropriately
- ✅ Readonly collections returned
- ✅ JSDoc comments on all public APIs
- ✅ No hardcoded paths or config
- ✅ Follows Thorg coding standards

---

**Checkpoint 7**: All testing complete. Final commit.

---

## Phase 8: Build & Verification

### Step 8.1: Compile TypeScript
```bash
./compile.sh
```

Verify no compilation errors.

---

### Step 8.2: Run All Tests
```bash
npm run test
```

Verify all tests pass.

---

### Step 8.3: Check Coverage
```bash
npm run test:coverage
```

Verify coverage meets targets (>80%).

---

### Step 8.4: Manual Smoke Test
Write small script to test manually:

```typescript
// test-script.ts
import { CombinedLogsCollectorFactory } from './thorg-core-ts';
import { Directory } from './thorg-core-ts';
import { utcMillis } from './thorg-core-ts';
import { NoOpOut } from 'thorg-core-shared-ts';

async function test() {
  const collector = CombinedLogsCollectorFactory.create(
    [new Directory('/path/to/logs')],
    'app' as LogFileBaseName,
    new NoOpOut()
  );
  
  const result = await collector.collect(
    {
      startMillis: utcMillis(Date.parse('2025-11-14T00:00:00Z')),
      endMillis: utcMillis(Date.parse('2025-11-14T23:59:59Z'))
    },
    new Directory('/tmp/output')
  );
  
  console.log('Result:', result);
}

test().catch(console.error);
```

Run and verify output.

---

**Checkpoint 8**: Build verified. Ready for integration.

---

## Implementation Timeline Estimate

### Phase 1: Foundation
**Time**: 2-3 hours
- Data types and errors are straightforward

### Phase 2: LogFileFinder
**Time**: 4-6 hours
- File pattern matching logic
- Comprehensive tests

### Phase 3: LogFileProcessor
**Time**: 6-8 hours
- Line-by-line processing is complex
- Error handling is critical
- Many edge cases to test

### Phase 4: CombinedLogsCollector
**Time**: 2-3 hours
- Mostly orchestration
- Tests leverage existing components

### Phase 5: Factory & Public API
**Time**: 1-2 hours
- Simple factory pattern

### Phase 6: Integration & Documentation
**Time**: 2-3 hours
- Documentation and polish

### Phase 7: Testing & Polish
**Time**: 3-4 hours
- E2E tests and edge cases

### Phase 8: Build & Verification
**Time**: 1-2 hours
- Final verification

**Total Estimate**: 21-31 hours (3-4 working days)

## Risk Mitigation

### Risk 1: Performance Issues with Large Files
**Mitigation**: Use streaming (readline) from start, test with large files early

### Risk 2: Timezone Confusion
**Mitigation**: Use UTC everywhere, explicit UtcMillis branded type

### Risk 3: Complex Error Handling
**Mitigation**: Start with simple error handling, iterate based on tests

### Risk 4: Unclear Requirements (Server Logs)
**Mitigation**: Focus on client logs only initially, mark as TODO for server logs

## Dependencies on External Clarification

**BLOCKED**: Implementation can proceed with CLIENT logs only.

If server logs details are provided later:
1. Add server log directories to configuration
2. Test with server log files
3. Potentially handle different timestamp formats if needed

## Summary

This implementation plan:
- ✅ Bottom-up approach (data types → components → orchestrator)
- ✅ Testable at each step
- ✅ Clear checkpoints for commits
- ✅ Realistic timeline estimates
- ✅ Risk mitigation strategies
- ✅ Aligned with Thorg patterns and principles
