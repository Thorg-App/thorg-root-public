# LogFileFinder: Detailed Design

## Purpose

Identifies log files that potentially contain logs within a specified UTC date range. Scans configured directories for files matching the Winston log naming pattern.

## Single Responsibility

**Find log files matching a date range pattern** - nothing more.

## Class Interface

```typescript
/**
 * Finds log files matching a date range across configured directories.
 * 
 * Scans directories for files matching Winston's pattern:
 * <basename>.<YYYY_MM_DD>.log[.rotationSuffix]
 * 
 * Example matches for basename "app" and date range 2025-11-14 to 2025-11-15:
 * - app.2025_11_14.log
 * - app.2025_11_14.log.1
 * - app.2025_11_14.log.2
 * - app.2025_11_15.log
 * 
 * Does NOT read file contents - only examines filenames.
 */
export class LogFileFinder {
  constructor(
    private readonly logDirectories: ReadonlyArray<IDirectory>,
    private readonly logFileBaseName: LogFileBaseName,
    private readonly out: Out
  ) {}

  /**
   * Finds all log files that could contain entries within the date range.
   * 
   * Strategy:
   * 1. Calculate date range (e.g., 2025-11-14 to 2025-11-15)
   * 2. For each date in range, look for files matching pattern
   * 3. Return all matching file paths
   * 
   * @param dateRange UTC date range (inclusive)
   * @returns Array of file paths matching the pattern, in discovery order
   * @throws CombinedLogsError if directory scanning fails critically
   */
  async findLogFiles(dateRange: DateRangeUTC): Promise<ReadonlyArray<FilePath>>
}
```

## Data Structures

### Input Types

```typescript
/**
 * UTC date range with millisecond precision.
 * Both start and end are INCLUSIVE.
 */
export interface DateRangeUTC {
  readonly startMillis: UtcMillis;
  readonly endMillis: UtcMillis;
}

/**
 * Branded type for UTC milliseconds since epoch.
 * Ensures we don't mix up timestamps with other numbers.
 */
export type UtcMillis = Branded<number, 'UtcMillis'>;

/**
 * Helper to create UtcMillis safely.
 */
export function utcMillis(value: number): UtcMillis {
  return value as UtcMillis;
}
```

### Output Types

```typescript
// Returns: ReadonlyArray<FilePath>
// FilePath is existing branded type from thorg-core-ts
```

## Algorithm

### Step 1: Calculate Date Strings in Range

```typescript
private calculateDateStringsInRange(dateRange: DateRangeUTC): string[] {
  const dateStrings: string[] = [];
  
  // Convert millis to Date objects
  const startDate = new Date(dateRange.startMillis);
  const endDate = new Date(dateRange.endMillis);
  
  // Iterate through each day in range
  const currentDate = new Date(startDate);
  currentDate.setUTCHours(0, 0, 0, 0); // Start of day in UTC
  
  while (currentDate <= endDate) {
    // Format as YYYY_MM_DD
    const year = currentDate.getUTCFullYear();
    const month = String(currentDate.getUTCMonth() + 1).padStart(2, '0');
    const day = String(currentDate.getUTCDate()).padStart(2, '0');
    const dateString = `${year}_${month}_${day}`;
    
    dateStrings.push(dateString);
    
    // Move to next day
    currentDate.setUTCDate(currentDate.getUTCDate() + 1);
  }
  
  return dateStrings;
}
```

**Example**:
- Input: `2025-11-14 10:30:00` to `2025-11-15 14:45:00`
- Output: `['2025_11_14', '2025_11_15']`

### Step 2: Scan Directories for Matching Files

```typescript
private async scanDirectoryForLogFiles(
  directory: IDirectory,
  dateStrings: string[]
): Promise<FilePath[]> {
  const matchingFiles: FilePath[] = [];
  
  try {
    // Read directory contents
    const entries = await fs.readdir(directory.path.path, { withFileTypes: true });
    
    for (const entry of entries) {
      if (!entry.isFile()) {
        continue; // Skip directories
      }
      
      // Check if filename matches pattern for any date in range
      if (this.matchesLogFilePattern(entry.name, dateStrings)) {
        const filePath = directory.resolve(entry.name);
        matchingFiles.push(filePath);
      }
    }
  } catch (error) {
    // Log error but don't throw - allow partial success
    this.out.error('Failed to scan directory', [
      directory.toVal('log-directory'),
      new ValError(error, 'scan-error')
    ]);
  }
  
  return matchingFiles;
}
```

### Step 3: Pattern Matching

```typescript
private matchesLogFilePattern(
  filename: string,
  dateStrings: string[]
): boolean {
  // Pattern: <basename>.<YYYY_MM_DD>.log[.N]
  // Examples: app.2025_11_14.log, app.2025_11_14.log.1
  
  const baseNameEscaped = this.logFileBaseName.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  
  for (const dateString of dateStrings) {
    // Match: basename.dateString.log OR basename.dateString.log.N
    const pattern = new RegExp(
      `^${baseNameEscaped}\\.${dateString}\\.log(\\.\\d+)?$`
    );
    
    if (pattern.test(filename)) {
      return true;
    }
  }
  
  return false;
}
```

**Examples**:
- `app.2025_11_14.log` ✅ matches
- `app.2025_11_14.log.1` ✅ matches
- `app.2025_11_14.log.2` ✅ matches
- `app.2025_11_15.log` ✅ matches (if in range)
- `app.2025_11_13.log` ❌ doesn't match (not in range)
- `server.2025_11_14.log` ❌ doesn't match (different basename)
- `app.2025_11_14.txt` ❌ doesn't match (wrong extension)

### Step 4: Combine Results

```typescript
async findLogFiles(dateRange: DateRangeUTC): Promise<ReadonlyArray<FilePath>> {
  this.out.info('Finding log files', [
    new Val(dateRange.startMillis, ValType.UTC_MILLIS, 'start-millis'),
    new Val(dateRange.endMillis, ValType.UTC_MILLIS, 'end-millis'),
    new Val(this.logFileBaseName, ValType.LOG_FILE_BASE_NAME, 'basename')
  ]);
  
  const dateStrings = this.calculateDateStringsInRange(dateRange);
  const allMatchingFiles: FilePath[] = [];
  
  for (const directory of this.logDirectories) {
    const filesInDir = await this.scanDirectoryForLogFiles(directory, dateStrings);
    allMatchingFiles.push(...filesInDir);
  }
  
  this.out.info('Found log files', [
    new Val(allMatchingFiles.length, ValType.COUNT, 'file-count')
  ]);
  
  return Object.freeze(allMatchingFiles);
}
```

## Error Handling

### Non-Critical Errors (Log and Continue)
- Directory doesn't exist → Log warning, skip directory
- Directory not readable → Log error, skip directory
- Individual file not accessible → Skip file, continue

### Critical Errors (Throw)
- Invalid date range (end < start) → Throw CombinedLogsError
- No directories configured → Throw CombinedLogsError

```typescript
export class CombinedLogsError extends ThorgBaseError {
  constructor(opts: ThorgErrorOptions) {
    super(opts);
    this.name = CombinedLogsError.name;
    Object.setPrototypeOf(this, CombinedLogsError.prototype);
  }
}
```

## Edge Cases

### 1. Date Range Spans Multiple Days
**Input**: `2025-11-14 23:00` to `2025-11-15 01:00`
**Output**: Files from both `2025_11_14` and `2025_11_15`
**Rationale**: Log file for 2025-11-14 contains entries up to 23:59:59

### 2. Date Range Within Single Day
**Input**: `2025-11-14 10:00` to `2025-11-14 14:00`
**Output**: Files from `2025_11_14` only
**Rationale**: Only one day's files needed

### 3. No Files Found
**Input**: Date range with no matching files
**Output**: Empty array `[]`
**Behavior**: Not an error - return empty array

### 4. Rotated Files
**Input**: Date range covering `2025-11-14`
**Output**: `[app.2025_11_14.log, app.2025_11_14.log.1, app.2025_11_14.log.2]`
**Rationale**: All rotation files for that date may contain relevant entries

### 5. Multiple Directories
**Input**: `[dir1, dir2]` with overlapping files
**Output**: Files from both directories (may include duplicates by name, different paths)
**Rationale**: Caller decides how to handle duplicates

### 6. Directory Missing
**Input**: Directory in config doesn't exist
**Output**: Log warning, continue with other directories
**Rationale**: Partial success pattern

## Performance Considerations

### Optimization: Date String Calculation
- Calculate date strings once, reuse for all directories
- Avoids redundant date arithmetic

### Optimization: Single Directory Pass
- One readdir() call per directory
- No recursive scanning (logs are top-level)

### Scalability
- **Best case**: 1-2 days, few rotations → ~2-10 files
- **Typical case**: 7 days → ~7-50 files
- **Worst case**: 30 days, many rotations → ~30-300 files

All scalable - no memory concerns for finding files.

## Testing Strategy

### Unit Tests (Mocked fs)

```typescript
describe('LogFileFinder', () => {
  describe('GIVEN valid date range', () => {
    it('THEN should find all matching files', async () => {
      // Mock fs.readdir to return test files
      // Assert correct files returned
    });
  });
  
  describe('GIVEN date range spanning multiple days', () => {
    it('THEN should include files from all days', async () => {
      // Test multi-day logic
    });
  });
  
  describe('GIVEN directory with rotated files', () => {
    it('THEN should include all rotation suffixes', async () => {
      // Test .log, .log.1, .log.2, etc.
    });
  });
});
```

### Integration Tests (Real Files)

```typescript
describe('LogFileFinder Integration', () => {
  let tmpDir: Directory;
  
  beforeEach(async () => {
    // Create tmp directory with sample log files
  });
  
  afterEach(async () => {
    // Clean up tmp directory
  });
  
  describe('GIVEN real log files in tmp directory', () => {
    it('THEN should find files matching date pattern', async () => {
      // Create: app.2025_11_14.log, app.2025_11_15.log
      // Assert: Both found for date range
    });
  });
});
```

## Dependencies

### Internal
- `thorg-core-shared-ts`: Branded, Out, Val, ValType, ThorgBaseError
- `core/file`: Directory, FilePath

### External (Node.js)
- `fs/promises`: readdir

## Logging

### Log Points

1. **Start**: Log date range and basename
2. **Per Directory**: Log directory being scanned
3. **Completion**: Log file count found
4. **Errors**: Log directory scan failures (non-critical)

### Example Log Output

```json
{"level":"info","message":"Finding log files","start-millis":1731589800000,"end-millis":1731676200000,"basename":"app"}
{"level":"info","message":"Scanning directory","directory":"/path/to/logs"}
{"level":"info","message":"Found log files","file-count":5}
```

## ValType Definitions

New ValTypes needed:

```typescript
export enum ValType {
  // ... existing types ...
  UTC_MILLIS = 'utc-millis',
  LOG_FILE_BASE_NAME = 'log-file-base-name',
  DATE_STRING_YYYY_MM_DD = 'date-string-yyyy-mm-dd',
}
```

## Summary

LogFileFinder provides a focused, efficient solution for file discovery:
- ✅ Single responsibility: Find files by pattern
- ✅ No file I/O: Only reads directory listings
- ✅ Error resilient: Partial success for directory failures
- ✅ Type-safe: Branded types for dates and basenames
- ✅ Testable: Mockable dependencies, clean interface
- ✅ KISS: Simple pattern matching, no complex logic
