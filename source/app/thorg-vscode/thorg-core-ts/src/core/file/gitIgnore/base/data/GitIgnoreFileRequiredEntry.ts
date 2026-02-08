/** Entry that is required to be in particular git ignore. */
export class GitIgnoreFileRequiredEntry {
  constructor(
    private readonly pattern: string,
    private readonly comment?: string
  ) {}

  public get gitIgnorePattern(): string {
    return this.pattern;
  }

  public get gitIgnoreComment(): string | undefined {
    return this.comment;
  }

  /**
   * Generates the complete git ignore entry including optional comment.
   */
  public toGitIgnoreEntry(): string {
    if (this.comment) {
      return `# ${this.comment}\n${this.pattern}`;
    } else {
      return this.pattern;
    }
  }
}
