import { PlatformDetector } from './PlatformDetector';

/**
 * Provides platform-specific Java executable name.
 *
 * On Windows, Java executables have `.exe` extension.
 * On Unix-like systems, they don't have an extension.
 */
export class JavaExecutableName {
  private static readonly JAVA_EXE_WINDOWS = 'java.exe';
  private static readonly JAVA_EXE_UNIX = 'java';

  /**
   * Returns the platform-appropriate Java executable name.
   *
   * @returns `java.exe` on Windows, `java` on Unix-like systems.
   */
  static get(): string {
    return PlatformDetector.isWindows()
      ? JavaExecutableName.JAVA_EXE_WINDOWS
      : JavaExecutableName.JAVA_EXE_UNIX;
  }
}
