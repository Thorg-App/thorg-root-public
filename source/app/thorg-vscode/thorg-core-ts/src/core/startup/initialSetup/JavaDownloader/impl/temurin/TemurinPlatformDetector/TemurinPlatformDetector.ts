import { TemurinPlatformInfo, TemurinOs, TemurinArch } from './TemurinPlatformInfo';

/**
 * Detects the current platform and architecture for Temurin JDK downloads.
 *
 * This builds on the existing platform detection utilities but adds architecture
 * detection and maps Node.js values to Temurin API values.
 */
export class TemurinPlatformDetector {
  /**
   * Detects the current platform and architecture.
   *
   * @returns TemurinPlatformInfo containing OS and architecture information
   * @throws Error if platform/architecture is unsupported
   */
  public static getPlatformInfo(): TemurinPlatformInfo {
    const os = this.detectOs();
    const arch = this.detectArch();
    return new TemurinPlatformInfo(os, arch);
  }

  /**
   * Maps Node.js process.platform to Temurin OS values.
   */
  private static detectOs(): TemurinOs {
    switch (process.platform) {
      case 'win32':
        return TemurinOs.WINDOWS;
      case 'linux':
        return TemurinOs.LINUX;
      case 'darwin':
        return TemurinOs.MAC;
      case 'sunos':
        return TemurinOs.SOLARIS;
      case 'aix':
        return TemurinOs.AIX;
      default:
        throw new Error(`Unsupported platform: ${process.platform}`);
    }
  }

  /**
   * Maps Node.js process.arch to Temurin architecture values.
   */
  private static detectArch(): TemurinArch {
    switch (process.arch) {
      case 'x64':
        return TemurinArch.X64;
      case 'ia32':
        return TemurinArch.X86;
      case 'arm64':
        return TemurinArch.AARCH64;
      case 'arm':
        return TemurinArch.ARM;
      case 'ppc64':
        return TemurinArch.PPC64;
      case 's390x':
        return TemurinArch.S390X;
      default:
        throw new Error(`Unsupported architecture: ${process.arch}`);
    }
  }

  /**
   * Convenience method to check if running on Windows.
   */
  public static isWindows(): boolean {
    return process.platform === 'win32';
  }

  /**
   * Convenience method to check if running on macOS.
   */
  public static isMac(): boolean {
    return process.platform === 'darwin';
  }

  /**
   * Convenience method to check if running on Linux.
   */
  public static isLinux(): boolean {
    return process.platform === 'linux';
  }
}
