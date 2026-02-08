import * as vscode from 'vscode';
import * as fs from 'fs';
import { DevSubCommand } from '../DevSubCommand';
import { ThorgClientProvider } from '@thorg/core-shared';

/** Configuration for benchmark test runs. */
interface BenchmarkConfig {
  charCount: number;
  iterations: number;
}

/** Results from a single benchmark configuration. */
interface BenchmarkResult {
  charCount: number;
  iterations: number;
  timingsMs: number[];
  p50Ms: number;
  p90Ms: number;
  p95Ms: number;
  minMs: number;
  maxMs: number;
  avgMs: number;
}

/**
 * Benchmarks HTTP round-trip times to the Thorg server with varying payload sizes.
 *
 * Tests character counts: 1,000 / 10,000 / 50,000 / 500,000 / 1,000,000
 * Outputs statistical results (P50, P90, P95) to /tmp/round-trip-benchmark-results.md
 */
export class BenchmarkRoundtripDevSubCommand implements DevSubCommand {
  private static readonly CHAR_COUNTS = [10, 1_000, 10_000, 50_000, 500_000, 1_000_000];
  private static readonly ITERATIONS_PER_TEST = 1000;
  private static readonly WARMUP_ITERATIONS = 100;
  private static readonly OUTPUT_FILE = '/tmp/round-trip-benchmark-results.md';

  constructor(private readonly thorgClientProvider: ThorgClientProvider) {}

  get uniqueName(): string {
    return 'Benchmark Round-Trip Time';
  }

  get description(): string {
    return 'Benchmarks HTTP round-trip times with varying payload sizes (1K to 1M chars)';
  }

  async func(): Promise<void> {
    const outputChannel = vscode.window.createOutputChannel('Benchmark Round-Trip');
    outputChannel.show();

    outputChannel.appendLine('Starting round-trip benchmark...\n');
    outputChannel.appendLine(`Warmup iterations: ${BenchmarkRoundtripDevSubCommand.WARMUP_ITERATIONS}`);
    outputChannel.appendLine(`Iterations per test: ${BenchmarkRoundtripDevSubCommand.ITERATIONS_PER_TEST}`);
    outputChannel.appendLine(`Character counts: ${BenchmarkRoundtripDevSubCommand.CHAR_COUNTS.join(', ')}\n`);

    try {
      const results: BenchmarkResult[] = [];

      for (const charCount of BenchmarkRoundtripDevSubCommand.CHAR_COUNTS) {
        outputChannel.appendLine(`Testing charCount=[${charCount}]...`);
        const result = await this.runBenchmark({
          charCount,
          iterations: BenchmarkRoundtripDevSubCommand.ITERATIONS_PER_TEST,
        });
        results.push(result);
        this.displayResultToChannel(outputChannel, result);
      }

      // Write results to file
      const markdown = this.generateMarkdownReport(results);
      await fs.promises.writeFile(BenchmarkRoundtripDevSubCommand.OUTPUT_FILE, markdown, 'utf-8');

      outputChannel.appendLine(`\nResults written to: ${BenchmarkRoundtripDevSubCommand.OUTPUT_FILE}`);
      vscode.window.showInformationMessage(
        `Benchmark complete. Results saved to ${BenchmarkRoundtripDevSubCommand.OUTPUT_FILE}`
      );
    } catch (error) {
      const errorMessage = error instanceof Error ? error.message : String(error);
      outputChannel.appendLine(`\nError during benchmark: ${errorMessage}`);
      vscode.window.showErrorMessage(`Benchmark failed: ${errorMessage}`);
    }
  }

  private async runBenchmark(config: BenchmarkConfig): Promise<BenchmarkResult> {
    const client = await this.thorgClientProvider.getClient();
    const timingsMs: number[] = [];

    // Warmup iterations to allow JIT compilation and connection pooling to stabilize
    for (let i = 0; i < BenchmarkRoundtripDevSubCommand.WARMUP_ITERATIONS; i++) {
      await client.devClient.benchmarkTurnaround(config.charCount);
    }

    // Actual measurements
    for (let i = 0; i < config.iterations; i++) {
      const startTime = performance.now();
      await client.devClient.benchmarkTurnaround(config.charCount);
      const endTime = performance.now();
      timingsMs.push(endTime - startTime);
    }

    return this.calculateStats(config, timingsMs);
  }

  private calculateStats(config: BenchmarkConfig, timingsMs: number[]): BenchmarkResult {
    const sorted = [...timingsMs].sort((a, b) => a - b);
    const sum = sorted.reduce((acc, val) => acc + val, 0);

    return {
      charCount: config.charCount,
      iterations: config.iterations,
      timingsMs: sorted,
      p50Ms: this.percentile(sorted, 0.5),
      p90Ms: this.percentile(sorted, 0.9),
      p95Ms: this.percentile(sorted, 0.95),
      minMs: sorted[0],
      maxMs: sorted[sorted.length - 1],
      avgMs: sum / sorted.length,
    };
  }

  private percentile(sortedValues: number[], p: number): number {
    const index = Math.floor(sortedValues.length * p);
    return sortedValues[Math.min(index, sortedValues.length - 1)];
  }

  private displayResultToChannel(channel: vscode.OutputChannel, result: BenchmarkResult): void {
    channel.appendLine(
      `  P50: ${result.p50Ms.toFixed(2)}ms | P90: ${result.p90Ms.toFixed(2)}ms | P95: ${result.p95Ms.toFixed(2)}ms`
    );
  }

  private generateMarkdownReport(results: BenchmarkResult[]): string {
    const timestamp = new Date().toISOString();
    const lines: string[] = [
      '# Round-Trip Benchmark Results',
      '',
      `Generated: ${timestamp}`,
      '',
      '## Summary',
      '',
      '| Char Count | P50 (ms) | P90 (ms) | P95 (ms) | Min (ms) | Max (ms) | Avg (ms) |',
      '|------------|----------|----------|----------|----------|----------|----------|',
    ];

    for (const result of results) {
      lines.push(
        `| ${result.charCount.toLocaleString()} | ${result.p50Ms.toFixed(2)} | ${result.p90Ms.toFixed(2)} | ${result.p95Ms.toFixed(2)} | ${result.minMs.toFixed(2)} | ${result.maxMs.toFixed(2)} | ${result.avgMs.toFixed(2)} |`
      );
    }

    lines.push('');
    lines.push('## Test Configuration');
    lines.push('');
    lines.push(`- Warmup iterations: ${BenchmarkRoundtripDevSubCommand.WARMUP_ITERATIONS}`);
    lines.push(`- Iterations per test: ${BenchmarkRoundtripDevSubCommand.ITERATIONS_PER_TEST}`);
    lines.push(`- Character counts tested: ${BenchmarkRoundtripDevSubCommand.CHAR_COUNTS.join(', ')}`);
    lines.push('');
    lines.push('## Raw Timings');
    lines.push('');

    for (const result of results) {
      lines.push(`### ${result.charCount.toLocaleString()} characters`);
      lines.push('');
      lines.push('```');
      lines.push(result.timingsMs.map((t) => t.toFixed(2)).join(', '));
      lines.push('```');
      lines.push('');
    }

    return lines.join('\n');
  }
}
