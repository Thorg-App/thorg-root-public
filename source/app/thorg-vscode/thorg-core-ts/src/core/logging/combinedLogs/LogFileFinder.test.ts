import { describe, it, expect, vi, beforeEach } from 'vitest';
import { LogFileFinder } from './LogFileFinder';
import { Directory } from '../../file/directory/Directory';
import { NoOpOutFactory } from '@thorg/core-shared';
import { DateRangeUTC, EpochMillis } from './data/DateRangeUTC';
import * as fs from 'fs/promises';
import { TestPaths } from '../../../testUtil/path';

// Mock fs module
vi.mock('fs/promises');

describe('LogFileFinder (Unit Tests)', () => {
  let finder: LogFileFinder;
  let mockDirectory: Directory;
  const outFactory = NoOpOutFactory.INSTANCE;

  beforeEach(() => {
    vi.clearAllMocks();
    mockDirectory = new Directory(TestPaths.custom('mock', 'logs'));
    finder = new LogFileFinder([mockDirectory], outFactory);
  });

  // NOTE: Tests for basic file finding scenarios (single day, multi-day, rotation suffixes)
  // are covered comprehensively by integration tests in LogFileFinder.integtest.ts.
  // Unit tests here focus on edge cases that benefit from isolation.

  describe('GIVEN directory read error', () => {
    describe('WHEN finding log files', () => {
      it('THEN should log error and return empty array', async () => {
        // GIVEN
        const dateRange: DateRangeUTC = {
          startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T10:00:00Z')),
          endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T14:00:00Z')),
        };

        vi.mocked(fs.readdir).mockRejectedValue(new Error('Permission denied'));

        // WHEN
        const result = await finder.findLogFiles(dateRange);

        // THEN
        expect(result).toHaveLength(0);
      });
    });
  });

  describe('GIVEN no matching files', () => {
    describe('WHEN finding log files', () => {
      it('THEN should return empty array', async () => {
        // GIVEN
        const dateRange: DateRangeUTC = {
          startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00Z')),
          endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59Z')),
        };

        const mockFiles = [
          { name: 'other.2025_11_14.log', isFile: () => true, isDirectory: () => false, isBlockDevice: () => false, isCharacterDevice: () => false, isSymbolicLink: () => false, isFIFO: () => false, isSocket: () => false }, // Wrong basename
          { name: 'app.2025_11_13.log', isFile: () => true, isDirectory: () => false, isBlockDevice: () => false, isCharacterDevice: () => false, isSymbolicLink: () => false, isFIFO: () => false, isSocket: () => false }, // Wrong date
        ];
        vi.mocked(fs.readdir).mockResolvedValue(mockFiles as any);

        // WHEN
        const result = await finder.findLogFiles(dateRange);

        // THEN
        expect(result).toHaveLength(0);
      });
    });
  });

  describe('GIVEN files with wrong extension', () => {
    describe('WHEN finding log files', () => {
      it('THEN should not match files without .log extension', async () => {
        // GIVEN
        const dateRange: DateRangeUTC = {
          startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00Z')),
          endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59Z')),
        };

        const mockFiles = [
          { name: 'app.2025_11_14.txt', isFile: () => true, isDirectory: () => false, isBlockDevice: () => false, isCharacterDevice: () => false, isSymbolicLink: () => false, isFIFO: () => false, isSocket: () => false }, // Wrong extension
          { name: 'app.2025_11_14.log.txt', isFile: () => true, isDirectory: () => false, isBlockDevice: () => false, isCharacterDevice: () => false, isSymbolicLink: () => false, isFIFO: () => false, isSocket: () => false }, // Extra extension
          { name: 'app.2025_11_14', isFile: () => true, isDirectory: () => false, isBlockDevice: () => false, isCharacterDevice: () => false, isSymbolicLink: () => false, isFIFO: () => false, isSocket: () => false }, // No extension
        ];
        vi.mocked(fs.readdir).mockResolvedValue(mockFiles as any);

        // WHEN
        const result = await finder.findLogFiles(dateRange);

        // THEN
        expect(result).toHaveLength(0);
      });
    });
  });
});
