import { PlatformType } from './PlatformType';

export class PlatformDetector {
  private static WINDOWS_PLATFORM_VALUE = 'win32';
  private static cachedPlatformType: PlatformType | null = null;
  private static cachedFileSeparator: string | null = null;

  public static get FILE_SEPARATOR(): string {
    if (PlatformDetector.cachedFileSeparator === null) {
      PlatformDetector.cachedFileSeparator = PlatformDetector.isWindows() ? '\\' : '/';
    }
    return PlatformDetector.cachedFileSeparator;
  }

  public static getPlatformType(): PlatformType {
    if (PlatformDetector.cachedPlatformType === null) {
      PlatformDetector.cachedPlatformType =
        process.platform === PlatformDetector.WINDOWS_PLATFORM_VALUE
          ? PlatformType.WINDOWS
          : PlatformType.UNIX_LIKE;
    }
    
    return PlatformDetector.cachedPlatformType;
  }

  public static isWindows(): boolean {
    return PlatformDetector.getPlatformType() === PlatformType.WINDOWS;
  }

  public static isUnixy(): boolean {
    return PlatformDetector.getPlatformType() === PlatformType.UNIX_LIKE;
  }

  /** Resets cached values. For testing only. */
  public static _resetCacheForTesting(): void {
    PlatformDetector.cachedPlatformType = null;
    PlatformDetector.cachedFileSeparator = null;
  }
}