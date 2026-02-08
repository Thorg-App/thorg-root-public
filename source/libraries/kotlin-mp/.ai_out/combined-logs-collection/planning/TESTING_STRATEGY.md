# Testing Strategy: Combined Logs Collection

## Overview

Comprehensive testing strategy following Thorg's patterns with GIVEN/WHEN/THEN structure, using Vitest for both unit and integration tests.

## Testing Layers

### 1. Unit Tests (Mocked Dependencies)
- Fast execution
- Test logic in isolation
- Mock file system operations
- Mock Out interface (logging)

### 2. Integration Tests (Real Files)
- Test with real file system
- Use tmp directories (cleaned up after tests)
- Test full workflows
- Verify actual file I/O

## Test File Organization

Following Thorg's collocated testing approach:

```
thorg-core-ts/src/core/logging/combinedLogs/
├── LogFileFinder.ts
├── LogFileFinder.test.ts              # Unit tests
├── LogFileFinder.integtest.ts         # Integration tests
├── LogFileProcessor.ts
├── LogFileProcessor.test.ts           # Unit tests
├── LogFileProcessor.integtest.ts      # Integration tests
├── CombinedLogsCollector.ts
├── CombinedLogsCollector.test.ts      # Unit tests
├── CombinedLogsCollector.integtest.ts # Integration tests
└── data/
    ├── DateRangeUTC.ts
    ├── ProcessingResult.ts
    └── CombinedLogsError.ts
```

## LogFileFinder Tests

### Unit Tests (LogFileFinder.test.ts)

```typescript
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { LogFileFinder } from './LogFileFinder';
import { Directory } from '../../file/directory/Directory';
import { NoOpOut } from 'thorg-core-shared-ts';
import * as fs from 'fs/promises';

// Mock fs module
vi.mock('fs/promises');

describe('LogFileFinder (Unit Tests)', () => {
  let finder: LogFileFinder;
  let mockDirectory: Directory;
  const mockOut = new NoOpOut();
  
  beforeEach(() => {
    vi.clearAllMocks();
    mockDirectory = new Directory('/mock/logs');
    finder = new LogFileFinder(
      [mockDirectory],
      'app' as LogFileBaseName,
      mockOut
    );
  });

  describe('GIVEN a date range within single day', () => {
    describe('WHEN finding log files', () => {
      it('THEN should look for files matching that date', async () => {
        // GIVEN
        const dateRange: DateRangeUTC = {
          startMillis: utcMillis(Date.parse('2025-11-14T10:00:00Z')),
          endMillis: utcMillis(Date.parse('2025-11-14T14:00:00Z'))
        };
        
        // Mock readdir to return sample files
        const mockFiles = [
          { name: 'app.2025_11_14.log', isFile: () => true },
          { name: 'app.2025_11_14.log.1', isFile: () => true },
          { name: 'app.2025_11_13.log', isFile: () => true }, // Different date
          { name: 'server.2025_11_14.log', isFile: () => true }, // Different basename
        ];
        vi.mocked(fs.readdir).mockResolvedValue(mockFiles as any);
        
        // WHEN
        const result = await finder.findLogFiles(dateRange);
        
        // THEN
        expect(result).toHaveLength(2);
        expect(result[0].path).toContain('app.2025_11_14.log');
        expect(result[1].path).toContain('app.2025_11_14.log.1');
      });
    });
  });

  describe('GIVEN a date range spanning multiple days', () => {
    describe('WHEN finding log files', () => {
      it('THEN should look for files from all dates in range', async () => {
        // GIVEN
        const dateRange: DateRangeUTC = {
          startMillis: utcMillis(Date.parse('2025-11-14T22:00:00Z')),
          endMillis: utcMillis(Date.parse('2025-11-15T02:00:00Z'))
        };
        
        const mockFiles = [
          { name: 'app.2025_11_14.log', isFile: () => true },
          { name: 'app.2025_11_15.log', isFile: () => true },
        ];
        vi.mocked(fs.readdir).mockResolvedValue(mockFiles as any);
        
        // WHEN
        const result = await finder.findLogFiles(dateRange);
        
        // THEN
        expect(result).toHaveLength(2);
      });
    });
  });

  describe('GIVEN directory read error', () => {
    describe('WHEN finding log files', () => {
      it('THEN should log error and return empty array', async () => {
        // GIVEN
        const dateRange: DateRangeUTC = {
          startMillis: utcMillis(Date.parse('2025-11-14T10:00:00Z')),
          endMillis: utcMillis(Date.parse('2025-11-14T14:00:00Z'))
        };
        
        vi.mocked(fs.readdir).mockRejectedValue(new Error('Permission denied'));
        
        // WHEN
        const result = await finder.findLogFiles(dateRange);
        
        // THEN
        expect(result).toHaveLength(0);
        // Verify error was logged (if using mock Out)
      });
    });
  });
});
```

### Integration Tests (LogFileFinder.integtest.ts)

```typescript
import { describe, it, expect, beforeAll, afterAll, beforeEach, afterEach } from 'vitest';
import { LogFileFinder } from './LogFileFinder';
import { Directory } from '../../file/directory/Directory';
import { FilePath } from '../../file/path/FilePath';
import { NoOpOut } from 'thorg-core-shared-ts';
import * as fs from 'fs/promises';
import * as path from 'path';
import * as os from 'os';

describe('LogFileFinder (Integration Tests)', () => {
  let baseTestTmpDir: string;
  let currentTestTmpDir: string;
  const out = new NoOpOut();

  beforeAll(async () => {
    baseTestTmpDir = path.join(
      os.tmpdir(),
      `thorg-log-finder-tests-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`
    );
    await fs.mkdir(baseTestTmpDir, { recursive: true });
  });

  afterAll(async () => {
    if (baseTestTmpDir) {
      await fs.rm(baseTestTmpDir, { recursive: true, force: true });
    }
  });

  beforeEach(async () => {
    const testId = `test-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`;
    currentTestTmpDir = path.join(baseTestTmpDir, testId);
    await fs.mkdir(currentTestTmpDir, { recursive: true });
  });

  afterEach(async () => {
    if (currentTestTmpDir) {
      await fs.rm(currentTestTmpDir, { recursive: true, force: true });
    }
  });

  describe('GIVEN real log files in tmp directory', () => {
    describe('WHEN finding files for date range', () => {
      it('THEN should find matching files', async () => {
        // GIVEN: Create sample log files
        await fs.writeFile(path.join(currentTestTmpDir, 'app.2025_11_14.log'), 'test');
        await fs.writeFile(path.join(currentTestTmpDir, 'app.2025_11_14.log.1'), 'test');
        await fs.writeFile(path.join(currentTestTmpDir, 'app.2025_11_15.log'), 'test');
        await fs.writeFile(path.join(currentTestTmpDir, 'app.2025_11_13.log'), 'test');
        
        const finder = new LogFileFinder(
          [new Directory(currentTestTmpDir)],
          'app' as LogFileBaseName,
          out
        );
        
        const dateRange: DateRangeUTC = {
          startMillis: utcMillis(Date.parse('2025-11-14T00:00:00Z')),
          endMillis: utcMillis(Date.parse('2025-11-14T23:59:59Z'))
        };
        
        // WHEN
        const result = await finder.findLogFiles(dateRange);
        
        // THEN
        expect(result).toHaveLength(2);
        const filenames = result.map(fp => path.basename(fp.path));
        expect(filenames).toContain('app.2025_11_14.log');
        expect(filenames).toContain('app.2025_11_14.log.1');
      });
    });
  });
});
```

## LogFileProcessor Tests

### Unit Tests (LogFileProcessor.test.ts)

```typescript
describe('LogFileProcessor (Unit Tests)', () => {
  describe('GIVEN valid log entries within date range', () => {
    it('THEN should include entries in output', async () => {
      // Test filtering logic with mocked file I/O
    });
  });

  describe('GIVEN log entries outside date range', () => {
    it('THEN should exclude entries from output', async () => {
      // Test timestamp filtering
    });
  });

  describe('GIVEN malformed JSON lines', () => {
    it('THEN should skip invalid lines and report errors', async () => {
      // Test error handling for invalid JSON
    });
  });

  describe('GIVEN missing timestamp field', () => {
    it('THEN should skip entry and report error', async () => {
      // Test timestamp validation
    });
  });

  describe('GIVEN invalid timestamp format', () => {
    it('THEN should skip entry and report error', async () => {
      // Test timestamp parsing error handling
    });
  });
});
```

### Integration Tests (LogFileProcessor.integtest.ts)

```typescript
describe('LogFileProcessor (Integration Tests)', () => {
  let tmpInputDir: Directory;
  let tmpOutputDir: Directory;

  beforeEach(async () => {
    // Create tmp directories
  });

  afterEach(async () => {
    // Clean up tmp directories
  });

  describe('GIVEN log file with mixed content', () => {
    describe('WHEN processing with date filter', () => {
      it('THEN should write only matching entries', async () => {
        // GIVEN: Create input file with entries
        const inputFile = tmpInputDir.resolve('test.log');
        const entries = [
          { timestamp: '2025-11-14T10:00:00Z', message: 'entry1' }, // In range
          { timestamp: '2025-11-14T09:00:00Z', message: 'entry2' }, // Before range
          { timestamp: '2025-11-14T11:00:00Z', message: 'entry3' }, // In range
          { timestamp: '2025-11-14T15:00:00Z', message: 'entry4' }, // After range
        ];
        
        const fileContent = entries.map(e => JSON.stringify(e)).join('\n');
        await fs.writeFile(inputFile.path, fileContent);
        
        // WHEN
        const processor = new LogFileProcessor(new NoOpOut());
        const dateRange: DateRangeUTC = {
          startMillis: utcMillis(Date.parse('2025-11-14T10:00:00Z')),
          endMillis: utcMillis(Date.parse('2025-11-14T12:00:00Z'))
        };
        
        const outputFile = tmpOutputDir.resolve('output.log');
        const result = await processor.processAndCombine(
          [inputFile],
          dateRange,
          outputFile
        );
        
        // THEN
        expect(result.entriesWritten).toBe(2);
        expect(result.filesProcessed).toBe(1);
        expect(result.filesFailed).toBe(0);
        
        const outputContent = await fs.readFile(outputFile.path, 'utf-8');
        expect(outputContent).toContain('entry1');
        expect(outputContent).toContain('entry3');
        expect(outputContent).not.toContain('entry2');
        expect(outputContent).not.toContain('entry4');
      });
    });
  });

  describe('GIVEN large log file', () => {
    it('THEN should process without memory issues', async () => {
      // Create file with 100K entries
      // Process and verify
      // Monitor memory usage stays reasonable
    });
  });

  describe('GIVEN file with malformed JSON', () => {
    it('THEN should skip bad lines and continue', async () => {
      const inputFile = tmpInputDir.resolve('malformed.log');
      const content = [
        JSON.stringify({ timestamp: '2025-11-14T10:00:00Z', message: 'good1' }),
        'this is not json',
        JSON.stringify({ timestamp: '2025-11-14T10:01:00Z', message: 'good2' }),
        '{ incomplete json',
        JSON.stringify({ timestamp: '2025-11-14T10:02:00Z', message: 'good3' }),
      ].join('\n');
      
      await fs.writeFile(inputFile.path, content);
      
      const processor = new LogFileProcessor(new NoOpOut());
      const dateRange: DateRangeUTC = {
        startMillis: utcMillis(Date.parse('2025-11-14T10:00:00Z')),
        endMillis: utcMillis(Date.parse('2025-11-14T11:00:00Z'))
      };
      
      const outputFile = tmpOutputDir.resolve('output.log');
      const result = await processor.processAndCombine(
        [inputFile],
        dateRange,
        outputFile
      );
      
      expect(result.entriesWritten).toBe(3);
      expect(result.linesSkipped).toBe(2);
      expect(result.errors).toHaveLength(2);
    });
  });
});
```

## CombinedLogsCollector Tests

### Integration Tests (End-to-End)

```typescript
describe('CombinedLogsCollector (Integration Tests)', () => {
  describe('GIVEN multiple log files across date range', () => {
    describe('WHEN collecting logs', () => {
      it('THEN should combine all matching entries', async () => {
        // GIVEN: Setup multiple log files
        // - app.2025_11_14.log with entries
        // - app.2025_11_14.log.1 with entries
        // - app.2025_11_15.log with entries
        
        // WHEN: Collect logs for date range
        const collector = new CombinedLogsCollector(
          finder,
          processor,
          out
        );
        
        const result = await collector.collect(dateRange, outputDir);
        
        // THEN: Verify combined output
        expect(result.successCount).toBeGreaterThan(0);
        expect(result.errorCount).toBe(0);
        
        // Verify output file exists and contains expected content
        const outputContent = await fs.readFile(
          result.outputFilePath.path,
          'utf-8'
        );
        expect(outputContent).toContain('expected content');
      });
    });
  });

  describe('GIVEN partial file failures', () => {
    it('THEN should continue and report errors', async () => {
      // Test error resilience
      // Create some valid files, some unreadable
      // Verify partial success
    });
  });
});
```

## Test Data Helpers

### Sample Log Entry Generator

```typescript
class LogEntryGenerator {
  static create(opts: {
    timestamp: string;
    logLevel?: string;
    message?: string;
    clazz?: string;
  }): string {
    return JSON.stringify({
      timestamp: opts.timestamp,
      logLevel: opts.logLevel ?? 'INFO',
      clazz: opts.clazz ?? 'TestClass',
      message: opts.message ?? 'Test message',
      values: []
    });
  }
  
  static createMany(count: number, startTime: Date): string[] {
    const entries: string[] = [];
    for (let i = 0; i < count; i++) {
      const timestamp = new Date(startTime.getTime() + i * 1000);
      entries.push(this.create({
        timestamp: timestamp.toISOString(),
        message: `Entry ${i}`
      }));
    }
    return entries;
  }
}
```

### Tmp Directory Helper

```typescript
class TmpTestDirectoryHelper {
  static async create(prefix: string): Promise<string> {
    const tmpDir = path.join(
      os.tmpdir(),
      `${prefix}-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`
    );
    await fs.mkdir(tmpDir, { recursive: true });
    return tmpDir;
  }
  
  static async cleanup(dir: string): Promise<void> {
    if (dir && dir.includes('tmp')) { // Safety check
      await fs.rm(dir, { recursive: true, force: true });
    }
  }
}
```

## Test Coverage Goals

### Minimum Coverage Targets
- **Unit tests**: 80% line coverage
- **Integration tests**: Cover all happy paths + critical error scenarios

### Key Scenarios to Cover

#### LogFileFinder
- ✅ Single day range
- ✅ Multi-day range
- ✅ Rotated files (.log.1, .log.2)
- ✅ Multiple directories
- ✅ Directory doesn't exist
- ✅ Directory read permission error
- ✅ No matching files found

#### LogFileProcessor
- ✅ Valid entries in range
- ✅ Entries outside range (filtered)
- ✅ Malformed JSON
- ✅ Missing timestamp field
- ✅ Invalid timestamp format
- ✅ Empty file
- ✅ Large file (100K+ entries)
- ✅ Multiple files
- ✅ File read error
- ✅ Output write error

#### CombinedLogsCollector
- ✅ End-to-end happy path
- ✅ Partial file failures
- ✅ No files found
- ✅ All files fail
- ✅ Output directory creation

## Running Tests

### Run All Tests
```bash
npm run test
```

### Run Unit Tests Only
```bash
npm run test -- --grep "Unit Tests"
```

### Run Integration Tests Only
```bash
npm run test -- --grep "Integration Tests"
```

### Run Single Test File
```bash
./single_vitest.sh LogFileFinder.test.ts
./single_vitest.sh LogFileProcessor.integtest.ts
```

### Run with Coverage
```bash
npm run test:coverage
```

## Test Performance

### Unit Tests
- **Target**: < 100ms per test suite
- **Rationale**: Fast feedback, mocked I/O

### Integration Tests
- **Target**: < 5 seconds per test suite
- **Rationale**: Real file I/O, but small test files

### Total Test Suite
- **Target**: < 30 seconds for all tests
- **Rationale**: Acceptable for pre-commit checks

## Continuous Integration

### Pre-commit Checks
```bash
# Run before committing
npm run test
npm run compile
```

### CI Pipeline
1. Run all tests (unit + integration)
2. Check coverage thresholds
3. Run compile check
4. Run linter

## Mock Strategy

### What to Mock (Unit Tests)
- File system operations (fs.readdir, fs.readFile, etc.)
- Out interface (use NoOpOut or mock)

### What NOT to Mock (Integration Tests)
- File system (use real tmp directories)
- Date operations (use real Date objects)

## Summary

This testing strategy ensures:
- ✅ Comprehensive coverage of functionality
- ✅ Fast unit tests with mocked dependencies
- ✅ Realistic integration tests with real files
- ✅ GIVEN/WHEN/THEN structure for clarity
- ✅ Proper cleanup of test resources
- ✅ Alignment with Thorg's testing patterns
- ✅ Balance between speed and thoroughness
