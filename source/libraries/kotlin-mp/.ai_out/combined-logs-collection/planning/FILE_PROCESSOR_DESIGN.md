# LogFileProcessor: Detailed Design

## Purpose

Reads log files line-by-line, filters entries by timestamp, and combines them into a single output file. Handles errors gracefully to ensure partial success.

## Single Responsibility

**Process and combine log entries from multiple files** - nothing more.

## Class Interface

```typescript
/**
 * Processes log files by filtering entries within a timestamp range
 * and combining them into a single output file.
 * 
 * Strategy:
 * - Reads files line-by-line (no full file loading)
 * - Filters by ISO8601 timestamp in each log entry
 * - Writes to output file incrementally
 * - Partial success: continues on individual line errors
 * 
 * Does NOT sort entries - combines in file order.
 */
export class LogFileProcessor {
  constructor(
    private readonly out: Out
  ) {}

  /**
   * Processes and combines log files into a single output file.
   * 
   * @param logFilePaths Files to process (in order)
   * @param dateRange UTC timestamp range for filtering (inclusive)
   * @param outputFilePath Where to write combined logs
   * @returns Result with success/error counts
   * @throws CombinedLogsError if output file cannot be created/written
   */
  async processAndCombine(
    logFilePaths: ReadonlyArray<FilePath>,
    dateRange: DateRangeUTC,
    outputFilePath: FilePath
  ): Promise<ProcessingResult>
}
```

## Data Structures

### Output Types

```typescript
/**
 * Result of processing log files.
 */
export interface ProcessingResult {
  /** Number of log entries successfully written */
  readonly entriesWritten: number;
  
  /** Number of files successfully processed (fully or partially) */
  readonly filesProcessed: number;
  
  /** Number of files that failed to process */
  readonly filesFailed: number;
  
  /** Number of lines that failed to parse or filter */
  readonly linesSkipped: number;
  
  /** Non-critical errors encountered (e.g., invalid JSON lines) */
  readonly errors: ReadonlyArray<ProcessingError>;
}

/**
 * Error encountered during processing.
 * Non-critical - processing continues.
 */
export interface ProcessingError {
  readonly filePath: FilePath;
  readonly lineNumber: number | undefined;
  readonly errorType: ProcessingErrorType;
  readonly message: string;
}

export enum ProcessingErrorType {
  FILE_READ_ERROR = 'file-read-error',
  JSON_PARSE_ERROR = 'json-parse-error',
  MISSING_TIMESTAMP = 'missing-timestamp',
  INVALID_TIMESTAMP = 'invalid-timestamp',
}
```

## Algorithm

### Step 1: Initialize Output File

```typescript
private async initializeOutputFile(outputFilePath: FilePath): Promise<void> {
  // Ensure parent directory exists
  const parentDir = new Directory(outputFilePath.parent());
  await parentDir.mkdirs();
  
  // Create empty output file (overwrite if exists)
  const outputFile = new AsgardFile(outputFilePath);
  await outputFile.writeText(''); // Initialize as empty
}
```

### Step 2: Process Each File

```typescript
async processAndCombine(
  logFilePaths: ReadonlyArray<FilePath>,
  dateRange: DateRangeUTC,
  outputFilePath: FilePath
): Promise<ProcessingResult> {
  await this.initializeOutputFile(outputFilePath);
  
  const result: ProcessingResultBuilder = {
    entriesWritten: 0,
    filesProcessed: 0,
    filesFailed: 0,
    linesSkipped: 0,
    errors: []
  };
  
  for (const logFilePath of logFilePaths) {
    try {
      const fileResult = await this.processFile(
        logFilePath,
        dateRange,
        outputFilePath
      );
      
      result.entriesWritten += fileResult.entriesWritten;
      result.filesProcessed += 1;
      result.linesSkipped += fileResult.linesSkipped;
      result.errors.push(...fileResult.errors);
      
    } catch (error) {
      // File-level error - log and continue with next file
      result.filesFailed += 1;
      result.errors.push({
        filePath: logFilePath,
        lineNumber: undefined,
        errorType: ProcessingErrorType.FILE_READ_ERROR,
        message: error instanceof Error ? error.message : String(error)
      });
      
      this.out.error('Failed to process log file', [
        new Val(logFilePath.path, ValType.FILE_PATH, 'log-file'),
        new ValError(error, 'file-error')
      ]);
    }
  }
  
  this.out.info('Completed log processing', [
    new Val(result.entriesWritten, ValType.COUNT, 'entries-written'),
    new Val(result.filesProcessed, ValType.COUNT, 'files-processed'),
    new Val(result.filesFailed, ValType.COUNT, 'files-failed'),
    new Val(result.linesSkipped, ValType.COUNT, 'lines-skipped')
  ]);
  
  return Object.freeze({
    ...result,
    errors: Object.freeze(result.errors)
  });
}
```

### Step 3: Process Single File (Line-by-Line)

```typescript
private async processFile(
  logFilePath: FilePath,
  dateRange: DateRangeUTC,
  outputFilePath: FilePath
): Promise<FileProcessingResult> {
  const result: FileProcessingResult = {
    entriesWritten: 0,
    linesSkipped: 0,
    errors: []
  };
  
  const fileStream = fs.createReadStream(logFilePath.path, {
    encoding: 'utf-8'
  });
  
  const rl = readline.createInterface({
    input: fileStream,
    crlfDelay: Infinity // Handle both \n and \r\n
  });
  
  let lineNumber = 0;
  const outputFile = new AsgardFile(outputFilePath);
  
  for await (const line of rl) {
    lineNumber++;
    
    if (!line.trim()) {
      continue; // Skip empty lines
    }
    
    const processResult = await this.processLine(
      line,
      lineNumber,
      logFilePath,
      dateRange,
      outputFile
    );
    
    if (processResult.written) {
      result.entriesWritten++;
    } else if (processResult.error) {
      result.linesSkipped++;
      result.errors.push(processResult.error);
    }
    // else: filtered out by timestamp (not counted as error)
  }
  
  return result;
}
```

### Step 4: Process Single Line

```typescript
private async processLine(
  line: string,
  lineNumber: number,
  logFilePath: FilePath,
  dateRange: DateRangeUTC,
  outputFile: AsgardFile
): Promise<LineProcessingResult> {
  try {
    // Parse JSON
    const logEntry = JSON.parse(line);
    
    // Extract timestamp
    const timestamp = logEntry.timestamp;
    if (!timestamp) {
      return {
        written: false,
        error: {
          filePath: logFilePath,
          lineNumber,
          errorType: ProcessingErrorType.MISSING_TIMESTAMP,
          message: 'Log entry missing timestamp field'
        }
      };
    }
    
    // Parse timestamp to millis
    const timestampMillis = this.parseTimestamp(timestamp);
    if (timestampMillis === undefined) {
      return {
        written: false,
        error: {
          filePath: logFilePath,
          lineNumber,
          errorType: ProcessingErrorType.INVALID_TIMESTAMP,
          message: `Invalid timestamp format: ${timestamp}`
        }
      };
    }
    
    // Filter by date range (inclusive)
    if (timestampMillis < dateRange.startMillis || 
        timestampMillis > dateRange.endMillis) {
      return { written: false }; // Filtered out (not an error)
    }
    
    // Write to output file
    await outputFile.appendLine(line);
    return { written: true };
    
  } catch (error) {
    // JSON parse error or other error
    return {
      written: false,
      error: {
        filePath: logFilePath,
        lineNumber,
        errorType: ProcessingErrorType.JSON_PARSE_ERROR,
        message: error instanceof Error ? error.message : 'Invalid JSON'
      }
    };
  }
}
```

### Step 5: Timestamp Parsing

```typescript
/**
 * Parses ISO8601 timestamp to UTC milliseconds.
 * Returns undefined if parsing fails.
 * 
 * Expected format: "2025-11-14T10:30:45.123Z"
 */
private parseTimestamp(timestamp: string): UtcMillis | undefined {
  try {
    // Date.parse() handles ISO8601 format
    const millis = Date.parse(timestamp);
    
    if (isNaN(millis)) {
      return undefined;
    }
    
    return utcMillis(millis);
  } catch {
    return undefined;
  }
}
```

## Error Handling

### Non-Critical Errors (Log and Continue)

**File-level**:
- File doesn't exist → Log error, skip file, continue
- File not readable → Log error, skip file, continue
- Empty file → Process successfully (0 entries written)

**Line-level**:
- Invalid JSON → Log warning, skip line, continue
- Missing timestamp → Log warning, skip line, continue
- Invalid timestamp format → Log warning, skip line, continue

### Critical Errors (Throw)

**Output file issues**:
- Cannot create output directory → Throw CombinedLogsError
- Cannot write to output file → Throw CombinedLogsError (after first successful write attempt)

**Rationale**: If we can't write output, the operation is fundamentally broken.

## Edge Cases

### 1. Empty Input Files
**Input**: File exists but has no content
**Output**: `entriesWritten: 0`, no errors
**Behavior**: Successfully processed (empty result)

### 2. All Entries Filtered Out
**Input**: File has entries, but all outside date range
**Output**: `entriesWritten: 0`, no errors
**Behavior**: Successfully processed (empty result)

### 3. Malformed JSON Lines
**Input**: Some lines are not valid JSON
**Output**: Skip malformed lines, log errors, continue
**Behavior**: Partial success

Example:
```
{"timestamp":"2025-11-14T10:00:00Z","message":"valid"}
this is not json
{"timestamp":"2025-11-14T11:00:00Z","message":"also valid"}
```
Result: 2 entries written, 1 line skipped, 1 error logged

### 4. Mixed Timestamp Formats
**Input**: Some entries have invalid timestamp formats
**Output**: Skip entries with invalid timestamps
**Behavior**: Partial success

### 5. Large Files
**Input**: Log file is 100+ MB
**Output**: Process line-by-line (streaming)
**Behavior**: No memory issues (readline streams)

### 6. No Files to Process
**Input**: Empty array of file paths
**Output**: `entriesWritten: 0, filesProcessed: 0`, no errors
**Behavior**: Successfully processed (empty result)

### 7. Output File Already Exists
**Input**: Output file exists with content
**Output**: Overwrite with new content
**Behavior**: Previous content is lost (design decision)

## Performance Considerations

### Streaming (No Full File Loading)
- Uses `readline` interface with stream
- Processes line-by-line
- Memory usage: O(1) per file (only current line in memory)

### Append Optimization
- Uses `AsgardFile.appendLine()` 
- Avoids reading entire output file for each append
- Efficient for large outputs

### Scalability
- **Best case**: 5 files, 1000 entries each → ~5000 lines processed
- **Typical case**: 20 files, 10000 entries each → ~200,000 lines processed
- **Worst case**: 100 files, 100,000 entries each → ~10M lines processed

All cases handle streaming - no memory concerns.

## Testing Strategy

### Unit Tests

```typescript
describe('LogFileProcessor', () => {
  describe('GIVEN valid log entries within date range', () => {
    it('THEN should write entries to output file', async () => {
      // Create tmp input file with entries
      // Process
      // Assert output file contains entries
    });
  });
  
  describe('GIVEN log entries outside date range', () => {
    it('THEN should filter out entries', async () => {
      // Create entries with timestamps outside range
      // Assert not written to output
    });
  });
  
  describe('GIVEN malformed JSON lines', () => {
    it('THEN should skip invalid lines and continue', async () => {
      // Mix valid and invalid JSON
      // Assert valid entries written, errors reported
    });
  });
  
  describe('GIVEN missing timestamp fields', () => {
    it('THEN should skip entries without timestamps', async () => {
      // Create entries without timestamp field
      // Assert skipped, error reported
    });
  });
});
```

### Integration Tests

```typescript
describe('LogFileProcessor Integration', () => {
  let tmpInputDir: Directory;
  let tmpOutputDir: Directory;
  
  beforeEach(async () => {
    // Create tmp directories
  });
  
  afterEach(async () => {
    // Clean up tmp directories
  });
  
  describe('GIVEN multiple log files with mixed content', () => {
    it('THEN should combine valid entries', async () => {
      // Create multiple input files
      // Process with date range
      // Assert combined output is correct
      // Assert error reporting is accurate
    });
  });
  
  describe('GIVEN large log file', () => {
    it('THEN should process without memory issues', async () => {
      // Create file with 100K+ entries
      // Process
      // Assert completes successfully
    });
  });
});
```

## Dependencies

### Internal
- `thorg-core-shared-ts`: Out, Val, ValType, ThorgBaseError
- `core/file`: FilePath, Directory, AsgardFile

### External (Node.js)
- `fs`: createReadStream
- `readline`: Interface for line-by-line reading

## Logging

### Log Points

1. **Start**: Log processing start with file count
2. **Per File**: Log file being processed
3. **Per Error**: Log individual errors (sampled if too many)
4. **Completion**: Log summary statistics

### Example Log Output

```json
{"level":"info","message":"Starting log processing","file-count":5}
{"level":"info","message":"Processing log file","file-path":"/logs/app.2025_11_14.log"}
{"level":"warn","message":"Invalid JSON line","file-path":"/logs/app.2025_11_14.log","line-number":42}
{"level":"info","message":"Completed log processing","entries-written":1234,"files-processed":5,"lines-skipped":3}
```

### Error Sampling Strategy

If too many line errors (>100), sample logging:
- Log first 50 errors
- Log message: "Skipping further line error logs (N total errors)"
- Include full error count in final result

**Rationale**: Avoid log spam for heavily corrupted files

## Output File Format

### File Naming

```typescript
function generateOutputFileName(dateRange: DateRangeUTC): string {
  // Format: combined_logs_<startMillis>_<endMillis>.<collectionDateUTC>.log
  const collectionDate = new Date();
  const year = collectionDate.getUTCFullYear();
  const month = String(collectionDate.getUTCMonth() + 1).padStart(2, '0');
  const day = String(collectionDate.getUTCDate()).padStart(2, '0');
  const dateCollected = `${year}_${month}_${day}`;
  
  return `combined_logs_${dateRange.startMillis}_${dateRange.endMillis}.${dateCollected}.log`;
}
```

**Example**: `combined_logs_1731589800000_1731676200000.2025_11_15.log`

### File Content

Plain text, one JSON log entry per line (NDJSON format):

```json
{"timestamp":"2025-11-14T10:00:00.123Z","logLevel":"INFO","clazz":"MyClass","message":"Log message","values":[...]}
{"timestamp":"2025-11-14T10:01:00.456Z","logLevel":"ERROR","clazz":"OtherClass","message":"Error occurred","values":[...]}
```

**No metadata added** - just concatenated log entries that match filter.

## ValType Definitions

Reuse existing ValTypes, potentially add:

```typescript
export enum ValType {
  // ... existing types ...
  LOG_ENTRY_COUNT = 'log-entry-count',
  LINE_NUMBER = 'line-number',
}
```

## Summary

LogFileProcessor provides efficient, resilient log processing:
- ✅ Single responsibility: Process and combine log files
- ✅ Streaming: Line-by-line processing (no memory issues)
- ✅ Error resilient: Partial success pattern for line/file errors
- ✅ Type-safe: Typed results and errors
- ✅ Testable: Clean interface, mockable dependencies
- ✅ KISS: Simple filtering logic, no sorting complexity
- ✅ Performance: Efficient for large files (streaming)
