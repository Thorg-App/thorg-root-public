import { ReadonlyGitIgnoreFile } from './impl/ReadonlyGitIgnoreFile';
import { GitIgnoreFileRequiredEntry } from './data';
import { AsgardFile } from '../../file';
import { IDirectory } from '../../directory';

export class GitIgnoreFile {
  private readonly file: AsgardFile;

  constructor(
    parentDirectoryOfGitIgnore: IDirectory,
    private readonly requiredEntries: GitIgnoreFileRequiredEntry[]
  ) {
    this.file = AsgardFile.fromPath(parentDirectoryOfGitIgnore.resolve('.gitignore'));
  }

  /**
   * This function will look through the contents of the file and will add any of the
   * missing required entries.
   *
   * Note: previously existing entries should stay in place.
   *
   * ### Limitation: does NOT handle inline comments
   * Does NOT handle inline comments
   *
   * Will end up adding duplicate entries if inline comments are used in previous entries.
   *
   * By inline comment we mean something like:
   * ```
   * node_modules/ # dependencies
   * ```
   *
   * */
  async addAllMissingRequiredEntriesIntoFile(): Promise<void> {
    let gitIgnoreContent = '';

    // Read existing content if file exists
    if (await this.file.existsAsync()) {
      gitIgnoreContent = await this.file.readText();
    }

    // Create readonly abstraction for optimized lookups
    const readonlyGitIgnoreFile = new ReadonlyGitIgnoreFile(gitIgnoreContent);

    // Find missing entries using optimized lookup
    const missingEntries = this.requiredEntries.filter(
      (entry) => !readonlyGitIgnoreFile.hasPatternNoProperSupportInlineComments(entry.gitIgnorePattern)
    );

    // If no missing entries, nothing to do
    if (missingEntries.length > 0) {
      // Build new content
      let newContent = gitIgnoreContent;

      // Ensure we have a newline at the end if file already has content
      if (newContent.length > 0 && !newContent.endsWith('\n')) {
        newContent += '\n';
      }

      // Add missing entries
      for (const entry of missingEntries) {
        // Add a blank line before the entry for readability, unless it's the very first line
        if (newContent.length > 0) {
          newContent += '\n';
        }
        newContent += entry.toGitIgnoreEntry() + '\n';
      }

      // Write the updated content
      await this.file.writeText(newContent);
    }
  }
}
