import { TruncationUtil } from '@thorg/core-shared';
import { ConfigManagerL1 } from '../configuration';

/** Separator between name and path in formatted labels */
const LABEL_SEPARATOR = ' - ';

/**
 * Formats labels for quick pick items, respecting maximum length constraints.
 *
 * Label format: `name - /truncated/path`
 * If the path is too long, it gets truncated from the front with ellipsis.
 */
export class QuickPickLabelFormatter {
  constructor(private readonly configManager: ConfigManagerL1) {}

  /**
   * Formats a vault label for display in quick picks.
   *
   * @param name - The vault name (displayed in full)
   * @param path - The vault path (may be truncated from front)
   * @returns Formatted label string: `name - path`
   */
  async formatVaultLabel(name: string, path: string): Promise<string> {
    const maxLength = await this.configManager.getMaxLengthForQuickPickLabel();
    const fixedPartLength = name.length + LABEL_SEPARATOR.length;
    const availableForPath = maxLength - fixedPartLength;

    // If path fits, return full label
    if (availableForPath >= path.length) {
      return `${name}${LABEL_SEPARATOR}${path}`;
    }

    // Truncate path from front if it doesn't fit
    const truncatedPath = TruncationUtil.truncateFromFront(path, Math.max(availableForPath, 4));
    return `${name}${LABEL_SEPARATOR}${truncatedPath}`;
  }
}
