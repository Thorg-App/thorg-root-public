import { describe, it, expect } from 'vitest';
import { type CollectInMemoryResult, type CollectionError } from './CollectInMemoryResult';
import { ProcessingErrorType } from '../../data/ProcessingResult';
import { AbsoluteFilePath } from '../../../../file/path/AbsoluteFilePath';
import { EpochMillis } from '../../data/EpochMillis';
import { DateRangeUTC } from '../../data/DateRangeUTC';
import { TestPaths } from '../../../../../testUtil/path';

describe('CollectInMemoryResult', () => {
  it('GIVEN successful collection THEN should have lines and no errors', () => {
    const dateRange: DateRangeUTC = {
      startMillis: EpochMillis.parseIso8601('2025-11-20T00:00:00Z')!,
      endMillis: EpochMillis.parseIso8601('2025-11-20T23:59:59Z')!,
    };

    const result: CollectInMemoryResult = {
      lines: [
        {
          timestamp: EpochMillis.now(),
          clazz: 'Test',
          level: 'info',
          message: 'Test',
          origin: 'vsc_main',
          sequenceNum: 1,
          values: [],
        },
      ],
      errors: [],
      dateRange,
    };

    expect(result.lines).toHaveLength(1);
    expect(result.errors).toHaveLength(0);
    expect(result.dateRange).toBe(dateRange);
  });

  it('GIVEN partial failure THEN should have both lines and errors', () => {
    const dateRange: DateRangeUTC = {
      startMillis: EpochMillis.parseIso8601('2025-11-20T00:00:00Z')!,
      endMillis: EpochMillis.parseIso8601('2025-11-20T23:59:59Z')!,
    };

    const result: CollectInMemoryResult = {
      lines: [
        {
          timestamp: EpochMillis.now(),
          clazz: 'Test',
          level: 'info',
          message: 'Test',
          origin: 'vsc_main',
          sequenceNum: 1,
          values: [],
        },
      ],
      errors: [
        {
          filePath: new AbsoluteFilePath(TestPaths.logFile('file.log')),
          lineNumber: 5,
          errorType: ProcessingErrorType.JSON_PARSE_ERROR,
          message: 'Invalid JSON',
        },
      ],
      dateRange,
    };

    expect(result.lines).toHaveLength(1);
    expect(result.errors).toHaveLength(1);
    expect(result.errors[0].errorType).toBe(ProcessingErrorType.JSON_PARSE_ERROR);
    expect(result.dateRange).toBe(dateRange);
  });

  it('GIVEN complete failure THEN should have no lines but have errors', () => {
    const dateRange: DateRangeUTC = {
      startMillis: EpochMillis.parseIso8601('2025-11-20T00:00:00Z')!,
      endMillis: EpochMillis.parseIso8601('2025-11-20T23:59:59Z')!,
    };

    const result: CollectInMemoryResult = {
      lines: [],
      errors: [
        {
          filePath: new AbsoluteFilePath(TestPaths.logFile('file.log')),
          lineNumber: undefined, // File-level error
          errorType: ProcessingErrorType.FILE_READ_ERROR,
          message: 'Cannot read file',
        },
      ],
      dateRange,
    };

    expect(result.lines).toHaveLength(0);
    expect(result.errors).toHaveLength(1);
    expect(result.errors[0].lineNumber).toBeUndefined();
    expect(result.dateRange).toBe(dateRange);
  });
});
