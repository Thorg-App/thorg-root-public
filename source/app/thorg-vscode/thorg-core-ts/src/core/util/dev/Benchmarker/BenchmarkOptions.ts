/**
 * Configuration options for benchmarking
 */
export interface BenchmarkOptions {
  iterations?: number;
  warmupIterations?: number;
  logProgress?: boolean;
  description?: string;
  shouldPrintDescription?: boolean;
}
