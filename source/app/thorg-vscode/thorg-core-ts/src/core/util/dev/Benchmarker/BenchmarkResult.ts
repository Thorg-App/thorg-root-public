import { AsgardFile } from '../../../file';
import { DevFile } from '../DevFile';

/**
 * Holds and formats the results of a benchmark run
 */
export class BenchmarkResult {
  private sortedTimesNano: bigint[];
  private totalTimeNano: bigint;

  constructor(
    public readonly rawTimesNano: bigint[],
    public readonly description?: string
  ) {
    this.sortedTimesNano = [...rawTimesNano].sort((a, b) => (a < b ? -1 : a > b ? 1 : 0));
    this.totalTimeNano = rawTimesNano.reduce((sum, time) => sum + time, 0n);
  }

  /**
   * Calculates the index for a given percentile
   */
  private getPIndex(size: number, p: number): number {
    if (size <= 0) {
      throw new Error(`Cannot calculate percentile index for empty list (size=${size})`);
    }
    if (p < 0 || p > 100) {
      throw new Error(`Percentile p must be between 0 and 100 (inclusive), but was ${p}`);
    }

    const rank = Math.ceil((p / 100.0) * size);
    const index = Math.max(0, Math.min(rank - 1, size - 1));
    return index;
  }

  /**
   * Gets the value at a given percentile
   */
  getPercentileValue(p: number): bigint | null {
    if (this.sortedTimesNano.length === 0) {
      return null;
    }
    const index = this.getPIndex(this.sortedTimesNano.length, p);
    return this.sortedTimesNano[index];
  }

  /**
   * Formats a number with thousand separators
   */
  private formatNumber(num: number | bigint): string {
    return num.toLocaleString();
  }

  /**
   * Converts nanoseconds to a more readable unit
   */
  private formatTime(nanos: bigint): { value: string; unit: string } {
    const NANO_IN_MICRO = 1000n;
    const NANO_IN_MILLI = 1000000n;
    const NANO_IN_SECOND = 1000000000n;

    if (nanos < NANO_IN_MICRO) {
      return { value: this.formatNumber(nanos), unit: 'ns' };
    } else if (nanos < NANO_IN_MILLI) {
      const micros = Number(nanos) / Number(NANO_IN_MICRO);
      return { value: micros.toFixed(2), unit: 'μs' };
    } else if (nanos < NANO_IN_SECOND) {
      const millis = Number(nanos) / Number(NANO_IN_MILLI);
      return { value: millis.toFixed(3), unit: 'ms' };
    } else {
      const seconds = Number(nanos) / Number(NANO_IN_SECOND);
      return { value: seconds.toFixed(3), unit: 's' };
    }
  }

  /**
   * Formats the benchmark results into a markdown table string
   * @returns The formatted table as a string
   */
  formatTable(): string {
    const size = this.sortedTimesNano.length;
    if (size === 0) {
      return 'BenchmarkResult: No data points available.';
    }

    const lines: string[] = [];

    // Add description if present
    if (this.description) {
      lines.push(`\n#### Benchmark: ${this.description}`);
    }

    // Collect all rows first to determine column widths
    const rows: Array<{ label: string; time: string; nanos: string }> = [];

    // Helper function to prepare row data
    const prepareRow = (label: string, valueNano: bigint | null): void => {
      if (valueNano === null) {
        return;
      }
      const formatted = this.formatTime(valueNano);
      const nanoStr = this.formatNumber(valueNano);
      rows.push({
        label,
        time: `${formatted.value} ${formatted.unit}`,
        nanos: nanoStr,
      });
    };

    // Prepare all data rows
    prepareRow('Min', this.sortedTimesNano[0]);
    prepareRow('P50 (Median)', this.getPercentileValue(50));

    if (size >= 10) {
      prepareRow('P90', this.getPercentileValue(90));
      prepareRow('P95', this.getPercentileValue(95));
      prepareRow('P99', this.getPercentileValue(99));
    }

    if (size >= 1000) {
      prepareRow('P99.9', this.getPercentileValue(99.9));
    }

    prepareRow('Max', this.sortedTimesNano[this.sortedTimesNano.length - 1]);
    prepareRow('Total', this.totalTimeNano);

    // Add iterations row
    rows.push({
      label: 'Iterations',
      time: this.formatNumber(size),
      nanos: '',
    });

    // Calculate column widths
    const col1Width = Math.max(6, ...rows.map((r) => r.label.length)); // "Metric" min width
    const col2Width = Math.max(10, ...rows.map((r) => r.time.length)); // "Time" min width
    const col3Width = Math.max(11, ...rows.map((r) => r.nanos.length)); // "Value (ns)" min width

    // Add table header
    lines.push(
      '\n| ' +
        'Metric'.padEnd(col1Width) +
        ' | ' +
        'Time'.padEnd(col2Width) +
        ' | ' +
        'Value (ns)'.padStart(col3Width) +
        ' |'
    );
    lines.push(
      '|' + '-'.repeat(col1Width + 2) + '|' + '-'.repeat(col2Width + 2) + '|' + '-'.repeat(col3Width + 1) + ':|'
    );

    // Add data rows with proper padding
    for (const row of rows) {
      lines.push(
        '| ' +
          row.label.padEnd(col1Width) +
          ' | ' +
          row.time.padEnd(col2Width) +
          ' | ' +
          row.nanos.padStart(col3Width) +
          ' |'
      );
    }

    return lines.join('\n');
  }

  /**
   * Prints formatted results to console
   */
  printFormattedTable(): void {
    console.log(this.formatTable());
  }

  toString(): string {
    return this.formatTable();
  }

  async writeToFile(path: string): Promise<void> {
    return AsgardFile.fromPathStr(path).writeText(this.formatTable());
  }

  writeToDevFile(asAppend: boolean = true): void {
    if (!asAppend) {
      throw new Error('BenchmarkResult.writeToDevFile only supports append mode (asAppend=true)');
    }

    DevFile.appendLine(this.formatTable(), false);
  }
}
