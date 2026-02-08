import * as path from 'path';
import { PlatformDetector } from '../../core/util/platform';

/**
 * Generates platform-appropriate paths for use in tests.
 *
 * This utility ensures tests work on both Unix and Windows by
 * providing syntactically valid paths for the current platform.
 * The paths don't need to exist - they're for mock comparisons.
 */
export class TestPaths {
  private static readonly IS_WINDOWS = PlatformDetector.isWindows();

  /**
   * Returns a mock workspace root path.
   * Unix: /workspace
   * Windows: C:\workspace
   */
  public static workspace(): string {
    return TestPaths.IS_WINDOWS ? 'C:\\workspace' : '/workspace';
  }

  /**
   * Returns a mock user home directory.
   * Unix: /home/user
   * Windows: C:\Users\TestUser
   */
  public static home(): string {
    return TestPaths.IS_WINDOWS ? 'C:\\Users\\TestUser' : '/home/user';
  }

  /**
   * Returns the filesystem root.
   * Unix: /
   * Windows: C:\
   */
  public static root(): string {
    return TestPaths.IS_WINDOWS ? 'C:\\' : '/';
  }

  /**
   * Returns a mock Java executable path.
   * Unix: /usr/bin/java
   * Windows: C:\Program Files\Java\bin\java.exe
   */
  public static javaExecutable(): string {
    return TestPaths.IS_WINDOWS ? 'C:\\Program Files\\Java\\bin\\java.exe' : '/usr/bin/java';
  }

  /**
   * Returns a mock vault path with the given name.
   * Unix: /path/to/{name}
   * Windows: C:\vaults\{name}
   */
  public static vaultPath(name: string): string {
    return TestPaths.IS_WINDOWS ? `C:\\vaults\\${name}` : `/path/to/${name}`;
  }

  /**
   * Returns a mock log file path.
   * Uses platform-aware path joining.
   */
  public static logFile(name: string): string {
    return path.join(TestPaths.root(), 'test', name);
  }

  /**
   * Returns a mock .thorg directory path.
   * Uses platform-aware path joining.
   */
  public static thorgDir(): string {
    return path.join(TestPaths.home(), '.thorg');
  }

  /**
   * Returns a mock JAR file path.
   * Uses platform-aware path joining.
   */
  public static jarPath(jarName: string): string {
    return path.join(TestPaths.root(), 'path', 'to', jarName);
  }

  /**
   * Platform-aware path.join wrapper.
   * Use this for building multi-segment paths.
   */
  public static join(...segments: string[]): string {
    return path.join(...segments);
  }

  /**
   * Build a custom absolute path from segments.
   * Prepends the platform-appropriate root.
   */
  public static custom(...segments: string[]): string {
    return path.join(TestPaths.root(), ...segments);
  }
}
