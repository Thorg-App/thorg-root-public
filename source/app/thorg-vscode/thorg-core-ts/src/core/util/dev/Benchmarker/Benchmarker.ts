import { BenchmarkOptions } from './BenchmarkOptions';
import { BenchmarkResult } from './BenchmarkResult';

/**
 * Main benchmarking class.
 *
 * Simple benchmarking utilities for TypeScript
 * Similar to the Kotlin BenchMarkerJVM implementation
 *
 * ### Example usage
 * ```ts
 * // Async function benchmarking
 * async function exampleAsyncUsage() {
 *   const asyncTask = async () => {
 *     // ... some async task
 *   };
 *
 *   // Run the benchmark
 *   const result = await BenchMarker.benchmarkAsync(asyncTask, {
 *     iterations: 100,
 *     warmupIterations: 5,
 *     logProgress: true,
 *     description: 'Example async task benchmark'
 *   });
 *
 *   // Print results
 *   console.log(result.toString());
 *   result.printFormattedTable();
 * }
 *
 * // Sync function benchmarking
 * function exampleSyncUsage() {
 *   const syncTask = () => {
 *     // ... some sync task
 *   };
 *
 *   // Run the benchmark
 *   const result = BenchMarker.benchmarkSync(syncTask, {
 *     iterations: 100,
 *     warmupIterations: 5,
 *     logProgress: true,
 *     description: 'Example sync task benchmark'
 *   });
 *
 *   // Print results
 *   console.log(result.toString());
 *   result.printFormattedTable();
 * }
 * ```
 */
export class BenchMarker {
  static readonly DEFAULT_NUMBER_OF_WARMUP_ITERATIONS = 1;
  static readonly DEFAULT_NUMBER_OF_ITERATIONS = 1000;

  /**
   * High-resolution time in nanoseconds (Node.js)
   * For browsers, you might need to use performance.now() * 1000000
   */
  private static getNanoTime(): bigint {
    if (typeof process !== 'undefined' && process.hrtime && process.hrtime.bigint) {
      // Node.js environment
      return process.hrtime.bigint();
    } else if (typeof performance !== 'undefined') {
      // Browser environment - convert milliseconds to nanoseconds
      // Note: This has lower precision than hrtime.bigint()
      return BigInt(Math.round(performance.now() * 1000000));
    } else {
      // Fallback - even lower precision
      return BigInt(Date.now()) * 1000000n;
    }
  }

  /**
   * Runs a benchmark on the provided async function
   *
   * @param runnable The async function to benchmark
   * @param description Optional description for the benchmark
   * @param options Configuration options for the benchmark
   * @returns A BenchmarkResult containing timing data
   */
  static async benchmarkAsync(
    runnable: () => Promise<void>,
    description?: string,
    options?: BenchmarkOptions
  ): Promise<BenchmarkResult>;
  /**
   * Runs a benchmark on the provided async function
   *
   * @param runnable The async function to benchmark
   * @param options Configuration options for the benchmark
   * @returns A BenchmarkResult containing timing data
   */
  static async benchmarkAsync(runnable: () => Promise<void>, options?: BenchmarkOptions): Promise<BenchmarkResult>;
  static async benchmarkAsync(
    runnable: () => Promise<void>,
    descriptionOrOptions?: string | BenchmarkOptions,
    optionsParam?: BenchmarkOptions
  ): Promise<BenchmarkResult> {
    let finalDescription: string | undefined;
    let finalOptions: BenchmarkOptions;

    if (typeof descriptionOrOptions === 'string') {
      // First overload: description provided as second parameter
      finalDescription = descriptionOrOptions;
      finalOptions = optionsParam ?? {};
    } else {
      // Second overload: options provided as second parameter
      finalOptions = descriptionOrOptions ?? {};
      finalDescription = finalOptions.description;
    }

    const {
      iterations = this.DEFAULT_NUMBER_OF_ITERATIONS,
      warmupIterations = this.DEFAULT_NUMBER_OF_WARMUP_ITERATIONS,
      logProgress = false,
      shouldPrintDescription = true,
    } = finalOptions;

    // Input validation
    if (iterations <= 0) {
      throw new Error(`Number of iterations must be positive (was ${iterations})`);
    }
    if (warmupIterations < 0) {
      throw new Error(`Number of warmup iterations cannot be negative (was ${warmupIterations})`);
    }

    if (shouldPrintDescription && finalDescription) {
      console.log(`Started [${finalDescription}], going to run for [${iterations}]...`);
    }

    // Warmup phase
    if (warmupIterations > 0) {
      if (logProgress) {
        console.log(`BenchMarker: Running ${warmupIterations} warm-up iterations...`);
      }

      for (let i = 0; i < warmupIterations; i++) {
        try {
          await runnable();
        } catch (e) {
          throw new Error(
            `Exception during benchmark warm-up phase (iteration ${i + 1}/${warmupIterations}): ${e}`
          );
        }
      }

      if (logProgress) {
        console.log('BenchMarker: Warm-up complete.');
      }
    }

    // Measurement phase
    const timesNano: bigint[] = [];
    const NANOS_IN_SECOND = 1000000000n;

    if (logProgress) {
      console.log(`BenchMarker: Running ${iterations} measurement iterations...`);
    }

    for (let i = 0; i < iterations; i++) {
      try {
        const startTime = this.getNanoTime();
        await runnable();
        const endTime = this.getNanoTime();
        const duration = endTime - startTime;

        if (duration > NANOS_IN_SECOND) {
          console.log(
            `Single run took ${Number(duration / NANOS_IN_SECOND)}s, ` + `iteration ${i + 1}/${iterations}.`
          );
        }

        if (duration >= 0n) {
          timesNano.push(duration);
        } else if (logProgress) {
          console.log(
            `BenchMarker: Warning - negative duration (${duration} ns) ` +
              `detected and skipped in iteration ${i + 1}.`
          );
        }
      } catch (e) {
        throw new Error(
          `Exception during benchmark measurement phase ` + `(iteration ${i + 1}/${iterations}): ${e}`
        );
      }
    }

    if (logProgress) {
      console.log('BenchMarker: Measurements complete.');
    }

    return new BenchmarkResult(timesNano, finalDescription);
  }

  /**
   * Runs a benchmark on the provided synchronous function
   *
   * @param runnable The synchronous function to benchmark
   * @param description Optional description for the benchmark
   * @param options Configuration options for the benchmark
   * @returns A BenchmarkResult containing timing data
   */
  static benchmarkSync(runnable: () => void, description?: string, options?: BenchmarkOptions): BenchmarkResult;
  /**
   * Runs a benchmark on the provided synchronous function
   *
   * @param runnable The synchronous function to benchmark
   * @param options Configuration options for the benchmark
   * @returns A BenchmarkResult containing timing data
   */
  static benchmarkSync(runnable: () => void, options?: BenchmarkOptions): BenchmarkResult;
  static benchmarkSync(
    runnable: () => void,
    descriptionOrOptions?: string | BenchmarkOptions,
    optionsParam?: BenchmarkOptions
  ): BenchmarkResult {
    let finalDescription: string | undefined;
    let finalOptions: BenchmarkOptions;

    if (typeof descriptionOrOptions === 'string') {
      // First overload: description provided as second parameter
      finalDescription = descriptionOrOptions;
      finalOptions = optionsParam ?? {};
    } else {
      // Second overload: options provided as second parameter
      finalOptions = descriptionOrOptions ?? {};
      finalDescription = finalOptions.description;
    }

    const {
      iterations = this.DEFAULT_NUMBER_OF_ITERATIONS,
      warmupIterations = this.DEFAULT_NUMBER_OF_WARMUP_ITERATIONS,
      logProgress = false,
      shouldPrintDescription = true,
    } = finalOptions;

    // Input validation
    if (iterations <= 0) {
      throw new Error(`Number of iterations must be positive (was ${iterations})`);
    }
    if (warmupIterations < 0) {
      throw new Error(`Number of warmup iterations cannot be negative (was ${warmupIterations})`);
    }

    if (shouldPrintDescription && finalDescription) {
      console.log(`Started [${finalDescription}], going to run for [${iterations}]...`);
    }

    // Warmup phase
    if (warmupIterations > 0) {
      if (logProgress) {
        console.log(`BenchMarker: Running ${warmupIterations} warm-up iterations...`);
      }

      for (let i = 0; i < warmupIterations; i++) {
        try {
          runnable();
        } catch (e) {
          throw new Error(
            `Exception during benchmark warm-up phase (iteration ${i + 1}/${warmupIterations}): ${e}`
          );
        }
      }

      if (logProgress) {
        console.log('BenchMarker: Warm-up complete.');
      }
    }

    // Measurement phase
    const timesNano: bigint[] = [];
    const NANOS_IN_SECOND = 1000000000n;

    if (logProgress) {
      console.log(`BenchMarker: Running ${iterations} measurement iterations...`);
    }

    for (let i = 0; i < iterations; i++) {
      try {
        const startTime = this.getNanoTime();
        runnable();
        const endTime = this.getNanoTime();
        const duration = endTime - startTime;

        if (duration > NANOS_IN_SECOND) {
          console.log(
            `Single run took ${Number(duration / NANOS_IN_SECOND)}s, ` + `iteration ${i + 1}/${iterations}.`
          );
        }

        if (duration >= 0n) {
          timesNano.push(duration);
        } else if (logProgress) {
          console.log(
            `BenchMarker: Warning - negative duration (${duration} ns) ` +
              `detected and skipped in iteration ${i + 1}.`
          );
        }
      } catch (e) {
        throw new Error(
          `Exception during benchmark measurement phase ` + `(iteration ${i + 1}/${iterations}): ${e}`
        );
      }
    }

    if (logProgress) {
      console.log('BenchMarker: Measurements complete.');
    }

    return new BenchmarkResult(timesNano, finalDescription);
  }
}
