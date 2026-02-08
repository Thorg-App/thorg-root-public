/**
 * Readonly abstraction for gitignore file content that provides optimized
 * pattern lookup using Set for O(1) performance.
 */
export class ReadonlyGitIgnoreFile {
  private readonly patterns: Set<string>;

  constructor(gitIgnoreContent: string) {
    this.patterns = new Set(
      gitIgnoreContent
        .split(/\r?\n/)
        .map((line) => line.trim())
        .filter((line) => line && !line.startsWith('#'))
    );
  }

  /**
   * Checks if a pattern exists in the gitignore content.
   * Uses Set lookup for O(1) performance.
   *
   * NOTE: this will only work on files WITHOUT inline comments. Meaning
   * if something is like `node_modules/ # dependencies` it will not match!
   * And if we are using this to deem whether to add something into the file we will
   * end up adding an extra entry (which is fine, just not as clean), and
   * we are aiming to use this on our own created files where we don't aim to use inline
   * comments. And again if there duplicate entry in gitignore file it will continue to work fine.
   */
  public hasPatternNoProperSupportInlineComments(pattern: string): boolean {
    return this.patterns.has(pattern);
  }
}
