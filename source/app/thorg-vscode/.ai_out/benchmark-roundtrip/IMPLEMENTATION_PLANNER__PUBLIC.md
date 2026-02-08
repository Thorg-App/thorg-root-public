# Implementation Plan: benchmark-roundtrip

## Summary

Create a VSCode dev subcommand that benchmarks HTTP round-trip times to the Thorg server endpoint `/dev/benchmark-turnaround?charCount=N`. The feature will follow the established sub-client pattern (like `VaultThorgServerClient`) by creating a new `DevThorgServerClient` interface and implementation, then expose it via `ThorgServerClient.devClient`. A new `BenchmarkRoundtripDevSubCommand` will use this client to test multiple character counts with statistical analysis (P50, P90, P95 percentiles) and write results to `/tmp/round-trip-benchmark-results.md`.

## Approach

**Chosen Approach:** Follow the existing `VaultThorgServerClient` pattern exactly:
1. Create interface `DevThorgServerClient` in `thorg-core-shared-ts` (shared layer)
2. Create implementation `DevThorgServerClientImpl` in the same layer
3. Add `devClient` property to `ThorgServerClient` interface
4. Wire up in `ThorgServerClientL1Impl` constructor
5. Create dev subcommand that uses the client

**Alternatives Considered:**
- Adding the benchmark method directly to `ThorgServerClient` - Rejected because dev-specific operations should be isolated in their own sub-client for SRP
- Creating client only in VSCode layer - Rejected because the sub-client pattern lives in `thorg-core-shared-ts`

## Implementation Steps

### Step 1: Create DevThorgServerClient Interface

**File:** `thorg-core-shared-ts/src/core/thorgClient/DevThorgServerClient.ts`

```typescript
/**
 * Development operations client for Thorg server.
 * Contains dev/test utilities that are not part of normal user workflows.
 */
export interface DevThorgServerClient {
  /**
   * Calls the benchmark turnaround endpoint to measure round-trip time.
   * The server returns a string of the specified character count.
   *
   * @param charCount - Number of characters to return (defaults to 100)
   * @returns The generated string from the server
   */
  benchmarkTurnaround(charCount: number): Promise<string>;
}
```

### Step 2: Create DevThorgServerClientImpl

**File:** `thorg-core-shared-ts/src/core/thorgClient/impl/DevThorgServerClientImpl.ts`

```typescript
import { DevThorgServerClient } from '../DevThorgServerClient';
import { ThorgServerClientL0 } from './ThorgServerClientImpl';

export class DevThorgServerClientImpl implements DevThorgServerClient {
  constructor(private readonly l0Client: ThorgServerClientL0) {}

  async benchmarkTurnaround(charCount: number): Promise<string> {
    return await this.l0Client.getCallWithRequest<string>(
      `dev/benchmark-turnaround?charCount=${encodeURIComponent(charCount.toString())}`
    );
  }
}
```

### Step 3: Create Unit Test for DevThorgServerClientImpl

**File:** `thorg-core-shared-ts/src/core/thorgClient/impl/DevThorgServerClientImpl.test.ts`

```typescript
import { describe, it, expect, beforeEach, vi } from 'vitest';
import { DevThorgServerClientImpl } from './DevThorgServerClientImpl';
import { ThorgServerClientL0 } from './ThorgServerClientImpl';

describe('DevThorgServerClientImpl', () => {
  let client: DevThorgServerClientImpl;
  let mockL0Client: {
    getCallWithRequest: ReturnType<typeof vi.fn>;
    postCallWithRequest: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    mockL0Client = {
      postCallWithRequest: vi.fn(),
      getCallWithRequest: vi.fn(),
    };
    client = new DevThorgServerClientImpl(mockL0Client as unknown as ThorgServerClientL0);
  });

  describe('benchmarkTurnaround', () => {
    it('GIVEN a char count WHEN benchmarkTurnaround is called THEN should call GET with correct URL', async () => {
      // GIVEN
      const charCount = 1000;
      const expectedResponse = 'x'.repeat(1000);
      mockL0Client.getCallWithRequest.mockResolvedValue(expectedResponse);

      // WHEN
      const result = await client.benchmarkTurnaround(charCount);

      // THEN
      expect(mockL0Client.getCallWithRequest).toHaveBeenCalledWith(
        'dev/benchmark-turnaround?charCount=1000'
      );
      expect(result).toEqual(expectedResponse);
    });

    it('GIVEN default char count WHEN benchmarkTurnaround is called THEN should encode parameter correctly', async () => {
      // GIVEN
      const charCount = 500000;
      mockL0Client.getCallWithRequest.mockResolvedValue('x'.repeat(500000));

      // WHEN
      await client.benchmarkTurnaround(charCount);

      // THEN
      expect(mockL0Client.getCallWithRequest).toHaveBeenCalledWith(
        'dev/benchmark-turnaround?charCount=500000'
      );
    });
  });
});
```

### Step 4: Update ThorgServerClient Interface

**File:** `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`

**Changes:**
1. Add import for `DevThorgServerClient`
2. Add `devClient` property to interface

```diff
import { VaultThorgServerClient } from './VaultThorgServerClient';
+import { DevThorgServerClient } from './DevThorgServerClient';
...
export interface ThorgServerClient extends ThorgLightClient {
  readonly baseUrl: ServerBaseUrl;
  readonly port: number;

  /** Vault management operations. */
  readonly vaultClient: VaultThorgServerClient;

+  /** Development/benchmark operations. */
+  readonly devClient: DevThorgServerClient;
...
```

### Step 5: Update ThorgServerClientL1Impl

**File:** `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`

**Changes:**
1. Add import for `DevThorgServerClientImpl`
2. Add `devClient` property declaration
3. Initialize in constructor

```diff
import { VaultThorgServerClientImpl } from './VaultThorgServerClientImpl';
+import { DevThorgServerClientImpl } from './DevThorgServerClientImpl';
...
export class ThorgServerClientL1Impl implements ThorgServerClient {
  private l0Client: ThorgServerClientL0;
  private out: Out;
  public readonly vaultClient: VaultThorgServerClient;
+  public readonly devClient: DevThorgServerClient;

  constructor(l0Client: ThorgServerClientL0, outFactory: OutFactory) {
    this.l0Client = l0Client;
    this.out = outFactory.getOutForClass('ThorgServerClientL1');
    this.vaultClient = new VaultThorgServerClientImpl(l0Client);
+    this.devClient = new DevThorgServerClientImpl(l0Client);
  }
```

### Step 6: Update Export Files

**File:** `thorg-core-shared-ts/src/core/thorgClient/impl/index.ts`

```diff
export { ThorgServerClientL0, ThorgServerClientL0Impl, ThorgServerClientL1Impl } from './ThorgServerClientImpl';
export { VaultThorgServerClientImpl } from './VaultThorgServerClientImpl';
+export { DevThorgServerClientImpl } from './DevThorgServerClientImpl';
```

**File:** `thorg-core-shared-ts/src/core/thorgClient/index.ts`

```diff
export { VaultThorgServerClient } from './VaultThorgServerClient';
+export { DevThorgServerClient } from './DevThorgServerClient';
```

### Step 7: Create BenchmarkRoundtripDevSubCommand

**File:** `src/vscode/commands/dev/sub/commands/BenchmarkRoundtripDevSubCommand.ts`

```typescript
import * as vscode from 'vscode';
import * as fs from 'fs';
import { DevSubCommand } from '../DevSubCommand';
import { ThorgClientProvider } from 'thorg-core-shared-ts';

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
  private static readonly CHAR_COUNTS = [1_000, 10_000, 50_000, 500_000, 1_000_000];
  private static readonly ITERATIONS_PER_TEST = 20;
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
      fs.writeFileSync(BenchmarkRoundtripDevSubCommand.OUTPUT_FILE, markdown, 'utf-8');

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
      p50Ms: this.percentile(sorted, 0.50),
      p90Ms: this.percentile(sorted, 0.90),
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
    channel.appendLine(`  P50: ${result.p50Ms.toFixed(2)}ms | P90: ${result.p90Ms.toFixed(2)}ms | P95: ${result.p95Ms.toFixed(2)}ms`);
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
```

### Step 8: Register the Dev Subcommand

**File:** `src/vscode/commands/dev/RunDevSubCommand.ts`

**Changes:**
1. Add import for `BenchmarkRoundtripDevSubCommand`
2. Add instance to the commands array

```diff
import { ThorgServerTimingDevSubCommand } from './sub/commands/ThorgServerTimingDevSubCommand';
+import { BenchmarkRoundtripDevSubCommand } from './sub/commands/BenchmarkRoundtripDevSubCommand';
...
  private registerDevSubCommands(): void {
    const commands: DevSubCommand[] = [
      new ExampleDevSubCommand(),
      new ThrowExceptionInCommandDSC(),
      new InfoMessageWithMarkdown(),
      new AsgardQuickPickExampleDSC(),
      new ShowReactViewAsTabDevSubCommand(this.thorgTabViewProvider, this.userNotifierL0),
      new WriteVSCodeThemeDevSubCommand(),
      new ThorgServerTimingDevSubCommand(this.thorgClientProvider),
+      new BenchmarkRoundtripDevSubCommand(this.thorgClientProvider),
      new UpdatePackageJsonCommand(),
    ];
    this.devSubCommands.push(...commands);
  }
```

## Dependencies and Sequencing

```
Step 1 (DevThorgServerClient interface)
    |
    v
Step 2 (DevThorgServerClientImpl) -----> Step 3 (Unit test for impl)
    |
    v
Step 4 (Update ThorgServerClient interface)
    |
    v
Step 5 (Update ThorgServerClientL1Impl)
    |
    v
Step 6 (Update exports)
    |
    v
Step 7 (BenchmarkRoundtripDevSubCommand) --> Step 8 (Register command)
```

**Parallelizable:**
- Step 3 can be written in parallel with Steps 4-6

## Testing Strategy

### Unit Tests

1. **DevThorgServerClientImpl.test.ts** (Step 3)
   - Verify correct URL formation with charCount parameter
   - Verify parameter encoding

### Integration Tests (Manual)

1. Run `./compile.sh` to verify compilation
2. Run `npm run test` to verify all tests pass
3. Run `./run.sh` to launch extension
4. Execute dev command: `Thorg: Run Dev Sub Command` -> `Benchmark Round-Trip Time`
5. Verify:
   - Output channel shows progress
   - Results file is created at `/tmp/round-trip-benchmark-results.md`
   - Results contain valid percentile data

### Test Commands

```bash
# Compile all
./compile.sh

# Run unit tests
npm run test

# Run specific test
./single_vitest.sh DevThorgServerClientImpl.test.ts
```

## Documentation Updates

No CLAUDE.md updates required - this follows existing patterns.

## Open Questions

1. **Iterations count**: The plan uses 20 iterations per char count. Is this sufficient for statistical significance? (Can be adjusted via constant)

2. **P95 vs MAX**: Requirements mention P50, P90, P95 percentiles. The existing `ThorgServerTimingDevSubCommand` uses MAX instead of P95. Should we match the existing command or use P95 as specified?

## Risks and Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Large payload (1M chars) may timeout | Low | Medium | Server caches responses; HTTP timeout should handle gracefully |
| Performance impact during benchmark | Low | Low | Dev-only command, explicitly triggered by user |
| File write permission to `/tmp/` | Low | Medium | `/tmp/` is universally writable; could add error handling |

## Files to Create

| File Path | Purpose |
|-----------|---------|
| `thorg-core-shared-ts/src/core/thorgClient/DevThorgServerClient.ts` | Interface for dev client |
| `thorg-core-shared-ts/src/core/thorgClient/impl/DevThorgServerClientImpl.ts` | Implementation |
| `thorg-core-shared-ts/src/core/thorgClient/impl/DevThorgServerClientImpl.test.ts` | Unit tests |
| `src/vscode/commands/dev/sub/commands/BenchmarkRoundtripDevSubCommand.ts` | VSCode command |

## Files to Modify

| File Path | Change |
|-----------|--------|
| `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts` | Add `devClient` property |
| `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts` | Import and wire up `DevThorgServerClientImpl` |
| `thorg-core-shared-ts/src/core/thorgClient/impl/index.ts` | Export `DevThorgServerClientImpl` |
| `thorg-core-shared-ts/src/core/thorgClient/index.ts` | Export `DevThorgServerClient` |
| `src/vscode/commands/dev/RunDevSubCommand.ts` | Import and register `BenchmarkRoundtripDevSubCommand` |
