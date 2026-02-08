import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { StructuredTestReporter } from '../test-utils/StructuredTestReporter.mjs';
import type { File, Task } from 'vitest';
import { access, unlink, mkdir, readFile } from 'fs/promises';
import * as path from 'path';

// Helper function to check if file exists
async function fileExists(filePath: string): Promise<boolean> {
  try {
    await access(filePath);
    return true;
  } catch {
    return false;
  }
}

describe('StructuredTestReporter', () => {
  let reporter: StructuredTestReporter;
  const testFilePath = path.join(process.cwd(), 'test-data', 'sample.test.ts');
  const markdownFilePath = path.join(process.cwd(), 'test-data', 'sample.test.result.md');

  beforeEach(async () => {
    reporter = new StructuredTestReporter();

    // Clean up any existing markdown file
    if (await fileExists(markdownFilePath)) {
      await unlink(markdownFilePath);
    }
  });

  afterEach(async () => {
    // Clean up test markdown file
    if (await fileExists(markdownFilePath)) {
      await unlink(markdownFilePath);
    }
  });

  describe('WHEN onFinished is called with test results', () => {
    it('THEN should create markdown file next to test file', async () => {
      // GIVEN
      const mockFile: File = createMockFile(testFilePath, [
        createMockSuite('TestSuite', [
          createMockTest('should pass', 'pass'),
        ]),
      ]);

      // Ensure directory exists
      const dir = path.dirname(testFilePath);
      if (!(await fileExists(dir))) {
        await mkdir(dir, { recursive: true });
      }

      // WHEN
      await reporter.onFinished([mockFile]);

      // THEN
      expect(await fileExists(markdownFilePath)).toBe(true);
    });

    it('THEN markdown should contain hierarchical structure', async () => {
      // GIVEN
      const mockFile: File = createMockFile(testFilePath, [
        createMockSuite('OuterSuite', [
          createMockSuite('InnerSuite', [
            createMockTest('should do something', 'pass'),
            createMockTest('should do another thing', 'fail'),
          ]),
        ]),
      ]);

      const dir = path.dirname(testFilePath);
      if (!(await fileExists(dir))) {
        await mkdir(dir, { recursive: true });
      }

      // WHEN
      await reporter.onFinished([mockFile]);

      // THEN
      const content = await readFile(markdownFilePath, 'utf-8');
      expect(content).toContain('📦 OuterSuite');
      expect(content).toContain('  📦 InnerSuite');
      expect(content).toContain('    ✅ should do something');
      expect(content).toContain('    ❌ should do another thing');
    });

    it('THEN markdown should include test status icons', async () => {
      // GIVEN
      const mockFile: File = createMockFile(testFilePath, [
        createMockSuite('Suite', [
          createMockTest('passing test', 'pass'),
          createMockTest('failing test', 'fail'),
          createMockTest('skipped test', 'skip'),
        ]),
      ]);

      const dir = path.dirname(testFilePath);
      if (!(await fileExists(dir))) {
        await mkdir(dir, { recursive: true });
      }

      // WHEN
      await reporter.onFinished([mockFile]);

      // THEN
      const content = await readFile(markdownFilePath, 'utf-8');
      expect(content).toContain('✅ passing test');
      expect(content).toContain('❌ failing test');
      expect(content).toContain('⏭️ skipped test');
    });
  });

  describe('GIVEN test file with different extensions', () => {
    it('WHEN test file is .test.ts THEN should create .test.result.md', async () => {
      // GIVEN
      const testPath = path.join(process.cwd(), 'test-data', 'example.test.ts');
      const expectedMarkdown = path.join(process.cwd(), 'test-data', 'example.test.result.md');
      const mockFile: File = createMockFile(testPath, [
        createMockTest('test', 'pass'),
      ]);

      const dir = path.dirname(testPath);
      if (!(await fileExists(dir))) {
        await mkdir(dir, { recursive: true });
      }

      // WHEN
      await reporter.onFinished([mockFile]);

      // THEN
      expect(await fileExists(expectedMarkdown)).toBe(true);

      // Cleanup
      if (await fileExists(expectedMarkdown)) {
        await unlink(expectedMarkdown);
      }
    });

    it('WHEN test file is .integtest.ts THEN should create .test.result.md', async () => {
      // GIVEN
      const testPath = path.join(process.cwd(), 'test-data', 'example.integtest.ts');
      const expectedMarkdown = path.join(process.cwd(), 'test-data', 'example.test.result.md');
      const mockFile: File = createMockFile(testPath, [
        createMockTest('test', 'pass'),
      ]);

      const dir = path.dirname(testPath);
      if (!(await fileExists(dir))) {
        await mkdir(dir, { recursive: true });
      }

      // WHEN
      await reporter.onFinished([mockFile]);

      // THEN
      expect(await fileExists(expectedMarkdown)).toBe(true);

      // Cleanup
      if (await fileExists(expectedMarkdown)) {
        await unlink(expectedMarkdown);
      }
    });
  });
});

// Helper functions to create mock Vitest objects
function createMockFile(filepath: string, tasks: Task[]): File {
  return {
    filepath,
    tasks,
    type: 'suite',
    name: path.basename(filepath),
    mode: 'run',
    meta: {},
    projectName: '',
  } as File;
}

function createMockSuite(name: string, tasks: Task[]): Task {
  return {
    type: 'suite',
    name,
    tasks,
    mode: 'run',
    meta: {},
  } as Task;
}

function createMockTest(
  name: string,
  state: 'pass' | 'fail' | 'skip' | 'todo'
): Task {
  return {
    type: 'test',
    name,
    mode: 'run',
    meta: {},
    result: {
      state,
      errors: state === 'fail' ? [{ message: 'Test failed' } as any] : undefined,
    },
  } as Task;
}
