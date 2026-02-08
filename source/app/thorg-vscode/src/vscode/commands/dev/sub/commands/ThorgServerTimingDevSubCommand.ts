import * as vscode from 'vscode';
import { DevSubCommand } from '../DevSubCommand';
import { SearchNotesRequest, ThorgClientProvider } from '@thorg/core-shared';

interface TimingResult {
  operation: string;
  timings: number[];
  p50: number;
  p90: number;
  max: number;
}

/**
 * [ThorgServerTimingDevSubCommand](thorg://notes/1kbvxkee7tnloet9maxme07)
 *
 * @AnchorPoint("anchor_point.tijq3aXNZqisiuUi3g3hMK0o") */
export class ThorgServerTimingDevSubCommand implements DevSubCommand {
  constructor(private readonly thorgClientProvider: ThorgClientProvider) {}

  get uniqueName(): string {
    return 'Thorg Server Timing Test';
  }

  get description(): string {
    return 'Times 100 PING and 100 search calls to measure server performance (P50, P90, MAX)';
  }

  async func(): Promise<void> {
    const outputChannel = vscode.window.createOutputChannel('Thorg Server Timing');
    outputChannel.show();

    outputChannel.appendLine('Starting Thorg Server timing test...\n');

    try {
      // Perform PING timing tests
      outputChannel.appendLine('Running 100 PING calls...');
      const pingResults = await this.timePingCalls(100);
      this.displayResults(outputChannel, pingResults);

      // Perform search timing tests
      outputChannel.appendLine('\nRunning 100 search calls...');
      const searchResults = await this.timeSearchCalls(100);
      this.displayResults(outputChannel, searchResults);

      outputChannel.appendLine('\nTiming test completed successfully!');

      // Display summary in info box
      const summaryMessage = this.createSummaryMessage(pingResults, searchResults);
      vscode.window.showInformationMessage(summaryMessage, { modal: true });
    } catch (error) {
      const errorMessage = error instanceof Error ? error.message : String(error);
      outputChannel.appendLine(`\nError during timing test: ${errorMessage}`);
      vscode.window.showErrorMessage(`Thorg Server timing test failed: ${errorMessage}`);
    }
  }

  private async timePingCalls(count: number): Promise<TimingResult> {
    const timings: number[] = [];
    const client = await this.thorgClientProvider.getClient();

    for (let i = 0; i < count; i++) {
      const startTime = performance.now();
      await client.ping();
      const endTime = performance.now();
      timings.push(endTime - startTime);
    }

    return this.calculateStats('PING', timings);
  }

  private async timeSearchCalls(count: number): Promise<TimingResult> {
    const timings: number[] = [];
    const searchRequest: SearchNotesRequest = {
      searchString: 'test',
      noteNameTruncationMaxLength: 100,
    };
    const client = await this.thorgClientProvider.getClient();

    for (let i = 0; i < count; i++) {
      const startTime = performance.now();
      await client.searchNotes(searchRequest);
      const endTime = performance.now();
      timings.push(endTime - startTime);
    }

    return this.calculateStats('Search', timings);
  }

  private calculateStats(operation: string, timings: number[]): TimingResult {
    // Sort timings for percentile calculations
    const sortedTimings = [...timings].sort((a, b) => a - b);

    const p50Index = Math.floor(sortedTimings.length * 0.5);
    const p90Index = Math.floor(sortedTimings.length * 0.9);

    return {
      operation,
      timings: sortedTimings,
      p50: sortedTimings[p50Index],
      p90: sortedTimings[p90Index],
      max: sortedTimings[sortedTimings.length - 1],
    };
  }

  private displayResults(outputChannel: vscode.OutputChannel, results: TimingResult): void {
    outputChannel.appendLine(`\n${results.operation} Results:`);
    outputChannel.appendLine(`  P50 (median): ${results.p50.toFixed(2)}ms`);
    outputChannel.appendLine(`  P90: ${results.p90.toFixed(2)}ms`);
    outputChannel.appendLine(`  MAX: ${results.max.toFixed(2)}ms`);
  }

  private createSummaryMessage(pingResults: TimingResult, searchResults: TimingResult): string {
    return [
      'Thorg Server Timing Test Results\n',
      `PING Operations (100 calls):`,
      `  • P50: ${pingResults.p50.toFixed(2)}ms`,
      `  • P90: ${pingResults.p90.toFixed(2)}ms`,
      `  • MAX: ${pingResults.max.toFixed(2)}ms`,
      '',
      `Search Operations (100 calls):`,
      `  • P50: ${searchResults.p50.toFixed(2)}ms`,
      `  • P90: ${searchResults.p90.toFixed(2)}ms`,
      `  • MAX: ${searchResults.max.toFixed(2)}ms`,
      '',
      'Detailed results available in the Output panel.',
    ].join('\n');
  }
}
