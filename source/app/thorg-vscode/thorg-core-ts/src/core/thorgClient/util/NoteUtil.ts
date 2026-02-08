import * as path from 'path';
import { ExistingNoteForNavigation, MatchedNotePreview, Note } from '@thorg/core-shared';

/**
 * Regex to split path on both forward slash and backslash.
 * Handles cross-platform paths regardless of source system.
 */
const PATH_SEPARATOR_REGEX = /[/\\]/;

export class NoteUtil {
  /**
   * Extracts the vault name (last segment) from a vault path.
   * Handles both forward and backward slashes for cross-platform compatibility.
   *
   * @param vaultPath Absolute path to the vault directory
   * @returns The vault name (directory name)
   * @throws Error if path results in empty vault name
   */
  static getVaultNameFromPath(vaultPath: string): string {
    const vaultName = vaultPath.split(PATH_SEPARATOR_REGEX).pop();

    if (vaultName === undefined || vaultName === '') {
      throw new Error(`Cannot extract vault name from path: ${vaultPath}`);
    }

    return vaultName;
  }

  static vaultNameWithoutPath(note: MatchedNotePreview): string {
    return NoteUtil.getVaultNameFromPath(note.preview.vault);
  }

  static getFilePath(result: MatchedNotePreview): string {
    return path.join(result.preview.vault, `${result.preview.name}.md`);
  }

  /**
   * Construct the file path for a Note.
   */
  static getFilePathFromNote(note: Note): string {
    return path.join(note.vault, `${note.name}.md`);
  }

  /**
   * Construct the file path for navigation to an existing note.
   */
  static getFilePathFromExistingNote(existingNote: ExistingNoteForNavigation): string {
    return path.join(existingNote.vaultPath, `${existingNote.name}.md`);
  }
}
