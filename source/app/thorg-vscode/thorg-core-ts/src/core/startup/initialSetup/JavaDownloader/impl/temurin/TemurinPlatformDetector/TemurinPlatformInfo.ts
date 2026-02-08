/**
 * Represents platform and architecture information for Temurin JDK downloads.
 */
export class TemurinPlatformInfo {
  constructor(
    public readonly os: TemurinOs,
    public readonly arch: TemurinArch
  ) {}

  /**
   * Returns the platform/architecture combination as a string for display purposes.
   */
  public toString(): string {
    return `${this.os}/${this.arch}`;
  }
}

/**
 * Operating system values supported by Temurin API.
 */
export enum TemurinOs {
  LINUX = 'linux',
  WINDOWS = 'windows',
  MAC = 'mac',
  SOLARIS = 'solaris',
  AIX = 'aix',
  ALPINE_LINUX = 'alpine-linux',
}

/**
 * Architecture values supported by Temurin API.
 */
export enum TemurinArch {
  X64 = 'x64',
  X86 = 'x86',
  X32 = 'x32',
  PPC64 = 'ppc64',
  PPC64LE = 'ppc64le',
  S390X = 's390x',
  AARCH64 = 'aarch64',
  ARM = 'arm',
  SPARCV9 = 'sparcv9',
  RISCV64 = 'riscv64',
}
