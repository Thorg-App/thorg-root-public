export class EnvUtil {
  /** Gets environment variable or throws if its not present. */
  static envOrThrow(key: string) {
    const value = process.env[key];

    if (value === undefined) {
      throw new Error(`Environment variable [${key}] is not set.`);
    }

    return value;
  }

  static envOrNull(key: string): string | null {
    const value = process.env[key];

    if (value === undefined) {
      return null;
    }

    return value;
  }

  /**
   * Checks if the server shutdown on startup should be skipped.
   * Used for development/debugging to preserve a running server.
   * @returns true if [THORG_DEV_DONT_STOP_SERVER_ON_STARTUP](thorg://notes/j3bt8e3ugj579zhhvvq5c8h) is set to 'true', false otherwise
   *
   * @AnchorPoint("anchor_point.CCoCA95QBa7sUurmicoKa5MU.E")
   */
  static shouldSkipServerShutdownOnStartup(): boolean {
    const envValue = process.env['THORG_DEV_DONT_STOP_SERVER_ON_STARTUP'];
    return envValue?.toLowerCase() === 'true';
  }
}
