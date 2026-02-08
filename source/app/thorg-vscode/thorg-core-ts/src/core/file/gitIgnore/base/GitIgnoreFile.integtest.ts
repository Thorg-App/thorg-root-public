import { describe, it, expect, beforeAll, afterAll, beforeEach, afterEach } from 'vitest';
import { GitIgnoreFile } from './GitIgnoreFile';
import { Directory } from '../../directory';
import * as fs from 'fs/promises';
import * as path from 'path';
import * as os from 'os';
import { GitIgnoreFileRequiredEntry } from './data';

describe('GitIgnoreFile Integration Tests', () => {
  let baseTestTmpDir: string;
  let currentTestTmpDir: string;

  beforeAll(async () => {
    baseTestTmpDir = path.join(
      os.tmpdir(),
      `thorg-gitignore-tests-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`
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

  describe('GitIgnoreFileRequiredEntry', () => {
    describe('GIVEN entry with pattern only', () => {
      it('THEN should create entry correctly', () => {
        // GIVEN
        const pattern = '*.log';

        // WHEN
        const entry = new GitIgnoreFileRequiredEntry(pattern);

        // THEN
        expect(entry.gitIgnorePattern).toBe('*.log');
        expect(entry.gitIgnoreComment).toBeUndefined();
        expect(entry.toGitIgnoreEntry()).toBe('*.log');
      });
    });

    describe('GIVEN entry with pattern and comment', () => {
      it('THEN should create entry with comment correctly', () => {
        // GIVEN
        const pattern = 'node_modules/';
        const comment = 'Dependencies directory';

        // WHEN
        const entry = new GitIgnoreFileRequiredEntry(pattern, comment);

        // THEN
        expect(entry.gitIgnorePattern).toBe('node_modules/');
        expect(entry.gitIgnoreComment).toBe('Dependencies directory');
        expect(entry.toGitIgnoreEntry()).toBe('# Dependencies directory\nnode_modules/');
      });
    });
  });

  describe('GitIgnoreFile.addAllMissingRequiredEntriesIntoFile', () => {
    describe('GIVEN new .gitignore file that does not exist', () => {
      describe('WHEN adding required entries', () => {
        it('THEN should create file with all entries', async () => {
          // GIVEN
          const gitIgnorePath = path.join(currentTestTmpDir, '.gitignore');
          const directory = new Directory(currentTestTmpDir);
          const requiredEntries = [
            new GitIgnoreFileRequiredEntry('node_modules/', 'Dependencies'),
            new GitIgnoreFileRequiredEntry('*.log'),
            new GitIgnoreFileRequiredEntry('dist/', 'Build output'),
          ];
          const gitIgnoreFile = new GitIgnoreFile(directory, requiredEntries);

          // WHEN
          await gitIgnoreFile.addAllMissingRequiredEntriesIntoFile();

          // THEN
          expect(await directory.resolve('.gitignore').existsAsync()).toBe(true);
          const content = await fs.readFile(gitIgnorePath, 'utf-8');
          expect(content).toContain('# Dependencies\nnode_modules/');
          expect(content).toContain('*.log');
          expect(content).toContain('# Build output\ndist/');
        });
      });
    });

    describe('GIVEN empty .gitignore file', () => {
      describe('WHEN adding required entries', () => {
        it('THEN should add all entries without extra blank lines', async () => {
          // GIVEN
          const gitIgnorePath = path.join(currentTestTmpDir, '.gitignore');
          await fs.writeFile(gitIgnorePath, '');
          const directory = new Directory(currentTestTmpDir);
          const requiredEntries = [
            new GitIgnoreFileRequiredEntry('*.log'),
            new GitIgnoreFileRequiredEntry('*.temp'),
          ];
          const gitIgnoreFile = new GitIgnoreFile(directory, requiredEntries);

          // WHEN
          await gitIgnoreFile.addAllMissingRequiredEntriesIntoFile();

          // THEN
          const content = await fs.readFile(gitIgnorePath, 'utf-8');
          expect(content).toBe('*.log\n\n*.temp\n');
        });
      });
    });

    describe('GIVEN .gitignore file with existing content', () => {
      describe('WHEN adding required entries that do not exist', () => {
        it('THEN should preserve existing content and add missing entries', async () => {
          // GIVEN
          const existingContent = 'existing_pattern/\n# Some comment\nanother_pattern';
          const gitIgnorePath = path.join(currentTestTmpDir, '.gitignore');
          await fs.writeFile(gitIgnorePath, existingContent);
          const directory = new Directory(currentTestTmpDir);
          const requiredEntries = [
            new GitIgnoreFileRequiredEntry('*.log', 'Log files'),
            new GitIgnoreFileRequiredEntry('*.temp'),
          ];
          const gitIgnoreFile = new GitIgnoreFile(directory, requiredEntries);

          // WHEN
          await gitIgnoreFile.addAllMissingRequiredEntriesIntoFile();

          // THEN
          const content = await fs.readFile(gitIgnorePath, 'utf-8');
          expect(content).toContain('existing_pattern/');
          expect(content).toContain('# Some comment');
          expect(content).toContain('another_pattern');
          expect(content).toContain('# Log files\n*.log');
          expect(content).toContain('*.temp');
          expect(content.startsWith(existingContent)).toBe(true);
        });
      });
    });

    describe('GIVEN .gitignore file with some existing required entries', () => {
      describe('WHEN adding required entries', () => {
        it('THEN should only add missing entries', async () => {
          // GIVEN
          const existingContent = 'node_modules/\n# Other stuff\n*.log';
          const gitIgnorePath = path.join(currentTestTmpDir, '.gitignore');
          await fs.writeFile(gitIgnorePath, existingContent);
          const directory = new Directory(currentTestTmpDir);
          const requiredEntries = [
            new GitIgnoreFileRequiredEntry('node_modules/'), // Already exists
            new GitIgnoreFileRequiredEntry('*.log'), // Already exists
            new GitIgnoreFileRequiredEntry('dist/'), // Missing
            new GitIgnoreFileRequiredEntry('*.temp'), // Missing
          ];
          const gitIgnoreFile = new GitIgnoreFile(directory, requiredEntries);

          // WHEN
          await gitIgnoreFile.addAllMissingRequiredEntriesIntoFile();

          // THEN
          const content = await fs.readFile(gitIgnorePath, 'utf-8');
          expect(content).toContain('node_modules/');
          expect(content).toContain('*.log');
          expect(content).toContain('dist/');
          expect(content).toContain('*.temp');
          // Should not duplicate existing entries
          expect((content.match(/node_modules\//g) || []).length).toBe(1);
          expect((content.match(/\*\.log/g) || []).length).toBe(1);
        });
      });
    });

    describe('GIVEN .gitignore file with all required entries', () => {
      describe('WHEN adding required entries', () => {
        it('THEN should not modify the file', async () => {
          // GIVEN
          const existingContent = 'node_modules/\n*.log\ndist/';
          const gitIgnorePath = path.join(currentTestTmpDir, '.gitignore');
          await fs.writeFile(gitIgnorePath, existingContent);
          const directory = new Directory(currentTestTmpDir);
          const requiredEntries = [
            new GitIgnoreFileRequiredEntry('node_modules/'),
            new GitIgnoreFileRequiredEntry('*.log'),
            new GitIgnoreFileRequiredEntry('dist/'),
          ];
          const gitIgnoreFile = new GitIgnoreFile(directory, requiredEntries);

          // WHEN
          await gitIgnoreFile.addAllMissingRequiredEntriesIntoFile();

          // THEN
          const content = await fs.readFile(gitIgnorePath, 'utf-8');
          expect(content).toBe(existingContent);
        });
      });
    });

    describe('GIVEN .gitignore file without trailing newline', () => {
      describe('WHEN adding required entries', () => {
        it('THEN should add newline before new entries', async () => {
          // GIVEN
          const existingContent = 'existing_pattern'; // No trailing newline
          const gitIgnorePath = path.join(currentTestTmpDir, '.gitignore');
          await fs.writeFile(gitIgnorePath, existingContent);
          const directory = new Directory(currentTestTmpDir);
          const requiredEntries = [new GitIgnoreFileRequiredEntry('*.log')];
          const gitIgnoreFile = new GitIgnoreFile(directory, requiredEntries);

          // WHEN
          await gitIgnoreFile.addAllMissingRequiredEntriesIntoFile();

          // THEN
          const content = await fs.readFile(gitIgnorePath, 'utf-8');
          expect(content).toBe('existing_pattern\n\n*.log\n');
        });
      });
    });

    describe('GIVEN complex gitignore patterns', () => {
      describe('WHEN adding various pattern types', () => {
        it('THEN should handle complex patterns correctly', async () => {
          // GIVEN
          const gitIgnorePath = path.join(currentTestTmpDir, '.gitignore');
          const directory = new Directory(currentTestTmpDir);
          const requiredEntries = [
            new GitIgnoreFileRequiredEntry('**/*.log', 'Log files everywhere'),
            new GitIgnoreFileRequiredEntry('!important.log', 'Keep this log'),
            new GitIgnoreFileRequiredEntry('/root-only.txt', 'Root level only'),
            new GitIgnoreFileRequiredEntry('temp*/'),
            new GitIgnoreFileRequiredEntry('[Bb]uild/'),
          ];
          const gitIgnoreFile = new GitIgnoreFile(directory, requiredEntries);

          // WHEN
          await gitIgnoreFile.addAllMissingRequiredEntriesIntoFile();

          // THEN
          const content = await fs.readFile(gitIgnorePath, 'utf-8');
          expect(content).toContain('# Log files everywhere\n**/*.log');
          expect(content).toContain('!important.log');
          expect(content).toContain('/root-only.txt');
          expect(content).toContain('temp*/');
          expect(content).toContain('[Bb]uild/');
        });
      });
    });

    describe('GIVEN no required entries', () => {
      describe('WHEN adding empty required entries', () => {
        it('THEN should not create or modify file', async () => {
          // GIVEN
          const directory = new Directory(currentTestTmpDir);
          const requiredEntries: GitIgnoreFileRequiredEntry[] = [];
          const gitIgnoreFile = new GitIgnoreFile(directory, requiredEntries);

          // WHEN
          await gitIgnoreFile.addAllMissingRequiredEntriesIntoFile();

          // THEN
          expect(await directory.resolve('.gitignore').existsAsync()).toBe(false);
        });
      });
    });

    describe('Performance validation', () => {
      describe('GIVEN large gitignore file with many required entries', () => {
        it('THEN should complete efficiently with optimized lookups', async () => {
          // GIVEN - Create a large gitignore file and many required entries
          const gitIgnorePath = path.join(currentTestTmpDir, '.gitignore');
          const existingPatterns = Array.from({ length: 500 }, (_, i) => `existing_pattern_${i}.tmp`);
          const existingContent = existingPatterns.join('\n');
          await fs.writeFile(gitIgnorePath, existingContent);

          const directory = new Directory(currentTestTmpDir);
          const requiredEntries = Array.from(
            { length: 500 },
            (_, i) => new GitIgnoreFileRequiredEntry(`new_pattern_${i}.tmp`)
          );
          const gitIgnoreFile = new GitIgnoreFile(directory, requiredEntries);

          // WHEN - Measure performance
          const startTime = performance.now();
          await gitIgnoreFile.addAllMissingRequiredEntriesIntoFile();
          const endTime = performance.now();
          const duration = endTime - startTime;

          // THEN - Should complete in reasonable time (less than 100ms)
          expect(duration).toBeLessThan(100);

          // Verify correctness
          const content = await fs.readFile(gitIgnorePath, 'utf-8');
          expect(content).toContain('existing_pattern_0.tmp');
          expect(content).toContain('existing_pattern_499.tmp');
          expect(content).toContain('new_pattern_0.tmp');
          expect(content).toContain('new_pattern_499.tmp');
        });
      });

      describe('GIVEN large gitignore with all patterns already existing', () => {
        it('THEN should detect existing patterns efficiently', async () => {
          // GIVEN
          const patterns = Array.from({ length: 1000 }, (_, i) => `pattern_${i}.tmp`);
          const content = patterns.join('\n');
          const gitIgnorePath = path.join(currentTestTmpDir, '.gitignore');
          await fs.writeFile(gitIgnorePath, content);

          const directory = new Directory(currentTestTmpDir);
          const requiredEntries = patterns.map((pattern) => new GitIgnoreFileRequiredEntry(pattern));
          const gitIgnoreFile = new GitIgnoreFile(directory, requiredEntries);

          // WHEN - Measure performance
          const startTime = performance.now();
          await gitIgnoreFile.addAllMissingRequiredEntriesIntoFile();
          const endTime = performance.now();
          const duration = endTime - startTime;

          // THEN - Should be very fast since no writes needed (less than 50ms)
          expect(duration).toBeLessThan(50);

          // Verify no changes made
          const finalContent = await fs.readFile(gitIgnorePath, 'utf-8');
          expect(finalContent).toBe(content);
        });
      });
    });
  });
});
