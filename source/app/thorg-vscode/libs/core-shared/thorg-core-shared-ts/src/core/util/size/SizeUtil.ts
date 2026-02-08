export class SizeUtil {
  static estimatePercentageWholeNumberResult(current: number, total: number): number {
    if (total === 0) {
      return 0;
    }

    // Calculate percentage and round to nearest whole number
    const percentage = (current / total) * 100;

    return Math.round(percentage);
  }
}
