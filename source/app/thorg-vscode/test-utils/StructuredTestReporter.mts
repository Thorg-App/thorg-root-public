/**
 * Custom Vitest reporter that displays test results in a clean nested structure.
 *
 * Shows the hierarchical organization of test suites and individual tests
 * with their pass/fail status.
 *
 * This reporter provides a formatted summary at the end of test execution.
 * It works alongside the default Vitest reporter which shows live test output.
 *
 * This reporter also writes test results to `.test.result.md` files next to each test file.
 * These files are gitignored and won't affect CI builds.
 *
 * Usage: Configured in vitest.intellij.test.config.mts alongside 'default' reporter
 *
 * @AnchorPoint("anchor_point.StructuredTestReporter")
 */
import type { Reporter, File, Task } from 'vitest';
import * as path from 'path';
import { writeFile } from 'fs/promises';

const COLORS = {
  RED: '\x1b[31m',
  RESET: '\x1b[0m',
};

export class StructuredTestReporter implements Reporter {
  async onFinished(files?: File[]) {
    if (!files) return;

    console.log('\n' + '='.repeat(80));
    console.log('Test Results');
    console.log('='.repeat(80) + '\n');

    for (const file of files) {
      if (file.tasks.length === 0) continue;

      console.log(`\n📄 ${this.getRelativePath(file.filepath)}`);
      this.processTasksRecursively(file.tasks, 1);

      // Write markdown file (gitignored, won't affect CI)
      await this.writeMarkdownFile(file);
    }

    console.log('\n' + '='.repeat(80) + '\n');
  }

  private async writeMarkdownFile(file: File): Promise<void> {
    try {
      const markdown = this.generateMarkdown(file);
      const markdownPath = this.getMarkdownFilePath(file.filepath);
      await writeFile(markdownPath, markdown, 'utf-8');
    } catch (error) {
      // Don't fail tests if markdown write fails
      console.error(`Failed to write markdown file for ${file.filepath}:`, error);
    }
  }

  private getMarkdownFilePath(testFilePath: string): string {
    const dir = path.dirname(testFilePath);
    const basename = path.basename(testFilePath);
    const nameWithoutExt = basename.replace(/\.(test|integtest|loadtest)\.(ts|tsx|mts)$/, '');
    return path.join(dir, `${nameWithoutExt}.test.result.md`);
  }

  private generateMarkdown(file: File): string {
    const lines: string[] = [];
    const timestamp = new Date().toLocaleString();
    lines.push(`# Test Results: ${this.getRelativePath(file.filepath)}`);
    lines.push('');
    lines.push(`**Test run:** ${timestamp}`);
    lines.push('');
    this.addTasksToMarkdown(file.tasks, 0, lines);
    return lines.join('\n');
  }

  private addTasksToMarkdown(tasks: Task[], depth: number, lines: string[]): void {
    this.processTasksWithOutput(tasks, depth, (indent, line) => {
      lines.push(`${indent}${line}`);
    });
  }

  private processTasksRecursively(tasks: Task[], depth: number) {
    this.processTasksWithOutput(tasks, depth, (indent, line, isFailed) => {
      if (isFailed) {
        console.log(`${indent}${COLORS.RED}${line}${COLORS.RESET}`);
      } else {
        console.log(`${indent}${line}`);
      }
    });
  }

  /**
   * Common logic for processing tasks recursively.
   * Uses strategy pattern - accepts an output callback to handle different output mechanisms
   * (console with colors vs plain text for markdown).
   *
   * @param tasks - The tasks to process
   * @param depth - Current nesting depth for indentation
   * @param outputFn - Callback that receives (indent, line, isFailed) and handles the output
   */
  private processTasksWithOutput(
    tasks: Task[],
    depth: number,
    outputFn: (indent: string, line: string, isFailed?: boolean) => void
  ): void {
    for (const task of tasks) {
      const indent = '  '.repeat(depth);

      if (task.type === 'suite') {
        outputFn(indent, `📦 ${task.name}`, false);
        if (task.tasks) {
          this.processTasksWithOutput(task.tasks, depth + 1, outputFn);
        }
      } else if (task.type === 'test') {
        const status = this.getStatusIcon(task);
        const isFailed = task.result?.state === 'fail';

        outputFn(indent, `${status} ${task.name}`, isFailed);

        // Show error if test failed
        if (isFailed && task.result?.errors) {
          for (const error of task.result.errors) {
            outputFn(indent + '  ', `❌ ${error.message}`, true);
          }
        }
      }
    }
  }

  private getStatusIcon(task: Task): string {
    switch (task.result?.state) {
      case 'pass':
        return '✅';
      case 'fail':
        return '❌';
      case 'skip':
        return '⏭️';
      default:
        return `[${task.result?.state}]`;
    }
  }

  private getRelativePath(filepath: string): string {
    return path.relative(process.cwd(), filepath);
  }
}

export default StructuredTestReporter;
