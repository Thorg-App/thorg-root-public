/**
 * Utility class for truncating strings for display purposes.
 */
export class TruncationUtil {
  /**
   * Truncates text from the front, adding an ellipsis prefix if truncation occurred.
   *
   * @param text - The text to potentially truncate
   * @param maxLength - Maximum allowed length (must be > ellipsis length)
   * @param ellipsis - The ellipsis string to prefix when truncating (default: '...')
   * @returns The original text if within limit, or truncated text with ellipsis prefix
   */
  static truncateFromFront(text: string, maxLength: number, ellipsis: string = '...'): string {
    if (maxLength <= ellipsis.length) {
      // Cannot produce meaningful output if maxLength is too small
      return ellipsis.substring(0, maxLength);
    }

    if (text.length <= maxLength) {
      return text;
    }

    const availableLength = maxLength - ellipsis.length;
    return ellipsis + text.substring(text.length - availableLength);
  }
}
