import { Out, OutFactory, Val, ValType, StatusBar } from '@thorg/core-shared';
import { NamedCommand } from '../../../../../startup';
import * as vscode from 'vscode';

/**
 * [thorg.singleNote.select.markdown.all](thorg://notes/16e0x7jaq7djw77lciayozt)
 *
 *  Almost @VibedIn(Gemeni2.5 + Claude-4-sonnet) */
export class SelectMarkdownAllCommand implements NamedCommand {
  private out: Out;
  private statusBar: StatusBar;

  constructor(outFactory: OutFactory, statusBar: StatusBar) {
    this.out = outFactory.getOutForClass("SelectMarkdownAllCommand");
    this.statusBar = statusBar;
  }

  /**
   * Finds the starting character index of the Markdown content in a note string.
   *
   * It assumes frontmatter is delimited by '---' at the beginning and end of the frontmatter block.
   *
   * @param text The full text of the note.
   * @returns The start index of the Markdown content.
   *          Returns 0 if no frontmatter is detected (e.g., text doesn't start with '---' followed by a newline).
   *          Returns text.length if only frontmatter is present.
   *          Returns -1 if frontmatter seems malformed (e.g., starts with '---' but no proper closing delimiter).
   */
  private findMarkdownStartIndex(text: string): number {
    const delimiter = '---';
    // VSCode documents typically use LF ('\n') internally, but handle CRLF ('\r\n') just in case.
    // We'll primarily check for '\n' as `document.getText()` usually normalizes.
    const newline = '\n';

    // 1. Check for initial delimiter: "---" followed by a newline.
    if (!text.startsWith(delimiter + newline)) {
      // This covers cases:
      // - Doesn't start with "---" at all.
      // - Starts with "---" but not immediately followed by a newline (e.g., "--- title: foo").
      this.out.debugNoWaiting(
        "No valid frontmatter start (expected '---' followed by newline). Assuming all content is Markdown."
      );
      return 0;
    }

    // 2. Find the end of the first delimiter line (position *after* the first '\n')
    // Since startsWith(delimiter + newline) is true, text.indexOf(newline) will be delimiter.length.
    const firstDelimiterLineEndPosition = text.indexOf(newline) + newline.length;

    // 3. Search for the closing delimiter pattern: '\n---\n'
    // Start searching from a point that could allow an empty frontmatter block (e.g. ---\n---).
    // The search for `\n---\n` should start effectively after the first `---`.
    const closingDelimiterPattern = newline + delimiter + newline;
    let closingDelimiterStartMatchIndex = text.indexOf(
      closingDelimiterPattern,
      firstDelimiterLineEndPosition - delimiter.length - newline.length
    );

    if (closingDelimiterStartMatchIndex !== -1) {
      // Markdown starts after the complete closing delimiter pattern
      this.out.debugNoWaiting("Found closing delimiter pattern '\\n---\\n'.");
      return closingDelimiterStartMatchIndex + closingDelimiterPattern.length;
    }

    // 4. Handle case where frontmatter ends with '\n---' at the very end of the file
    const closingDelimiterAtEOFPattern = newline + delimiter;
    if (text.endsWith(closingDelimiterAtEOFPattern)) {
      // Ensure this EOF pattern is indeed *after* the first delimiter line.
      const potentialEOFIndex = text.length - closingDelimiterAtEOFPattern.length;
      // Check if this is the *second* delimiter
      if (potentialEOFIndex >= firstDelimiterLineEndPosition - newline.length) {
        this.out.debugNoWaiting("Frontmatter ends with '---' at EOF. No markdown content follows.");
        return text.length; // Markdown starts at EOF (i.e., content is empty)
      }
    }

    this.out.warnNoWaiting("Malformed frontmatter: Closing '---' not found in expected format after initial '---'.");
    return -1; // Indicates malformed frontmatter (e.g., only an opening delimiter was found)
  }

  /**
   * Finds the first non-blank line starting from the given index.
   *
   * @param text The full text to search within.
   * @param startIndex The index to start searching from.
   * @returns The start index of the first non-blank line, or the original startIndex
   *          if no non-blank line is found (meaning all remaining content is whitespace).
   */
  private findFirstNonBlankLineIndex(text: string, startIndex: number): number {
    // If we're already at or past the end, return the start index
    if (startIndex >= text.length) {
      return startIndex;
    }

    let currentIndex = startIndex;

    while (currentIndex < text.length) {
      // Find the start of the current line
      const lineStart = currentIndex;

      // Find the end of the current line
      let lineEnd = text.indexOf('\n', currentIndex);
      if (lineEnd === -1) {
        // Last line doesn't end with newline
        lineEnd = text.length;
      }

      // Extract the line content (without the newline)
      const lineContent = text.substring(lineStart, lineEnd);

      // Check if line has any non-whitespace content
      if (lineContent.trim().length > 0) {
        // Found first non-blank line, return its start index
        return lineStart;
      }

      // Move to the next line (skip the newline character)
      currentIndex = lineEnd + 1;
    }

    // No non-blank line found, return original start index to select all markdown content
    return startIndex;
  }

  private async execute(): Promise<void> {
    const editor = vscode.window.activeTextEditor;
    if (!editor) {
      this.out.warnNoWaiting('no_active_editor_for_select_markdown');
      vscode.window.showWarningMessage('No active text editor.');
      this.statusBar.showStatusBarMessage('No active text editor');
      return;
    }

    const document = editor.document;
    const fullText = document.getText();

    if (fullText.length === 0) {
      this.out.infoNoWaiting('empty_document_nothing_to_select', new Val(document.fileName, ValType.FILE_PATH));
      return; // Nothing to select
    }

    const markdownStartIndex = this.findMarkdownStartIndex(fullText);

    if (markdownStartIndex === 0) {
      // No frontmatter, or what looked like frontmatter start was invalid. Select all.
      this.out.infoNoWaiting(
        'no_frontmatter_detected_or_invalid_start_selecting_all',
        new Val(document.fileName, ValType.FILE_PATH)
      );
      const firstNonBlankIndex = this.findFirstNonBlankLineIndex(fullText, 0);
      const startPosition = document.positionAt(firstNonBlankIndex);
      const endPosition = document.positionAt(fullText.length);
      editor.selection = new vscode.Selection(startPosition, endPosition);
    } else if (markdownStartIndex === -1) {
      // Malformed frontmatter (e.g., starts with '---' but no proper closing)
      this.out.warnNoWaiting('malformed_frontmatter_cannot_select_markdown', new Val(document.fileName, ValType.FILE_PATH));

      vscode.window.showInformationMessage(
        'Could not select Markdown. Frontmatter seems incomplete or malformed.'
      );
      this.statusBar.showStatusBarMessage('Could not select Markdown. Frontmatter seems incomplete or malformed');
    } else if (markdownStartIndex >= fullText.length) {
      // All frontmatter, no markdown content (or markdown starts at EOF)
      this.out.infoNoWaiting('only_frontmatter_no_markdown_to_select', new Val(document.fileName, ValType.FILE_PATH));

      const endPosition = document.positionAt(fullText.length);
      editor.selection = new vscode.Selection(endPosition, endPosition); // Empty selection at the end
      vscode.window.showInformationMessage(
        'Note appears to contain only frontmatter. No Markdown content to select.'
      );
      this.statusBar.showStatusBarMessage(
        'Note appears to contain only frontmatter. No Markdown content to select'
      );
    } else {
      // Valid frontmatter and markdown content exists
      const firstNonBlankIndex = this.findFirstNonBlankLineIndex(fullText, markdownStartIndex);
      const startPosition = document.positionAt(firstNonBlankIndex);
      const endPosition = document.positionAt(fullText.length);

      editor.selection = new vscode.Selection(startPosition, endPosition);

      const isSelectingFromFirstNonBlank = firstNonBlankIndex > markdownStartIndex;
      this.out.infoNoWaiting(
        'markdown_selected_successfully',
        new Val(document.fileName, ValType.FILE_PATH),
        new Val(markdownStartIndex, ValType.COUNT, 'markdownStartIndex'),
        new Val(firstNonBlankIndex, ValType.COUNT, 'firstNonBlankIndex'),
        new Val(isSelectingFromFirstNonBlank, ValType.BOOLEAN, 'startingFromFirstNonBlankLine')
      );

      this.statusBar.showStatusBarMessage('Markdown selected successfully.');
    }
  }

  func(): Promise<void> {
    return this.execute();
  }

  get id(): string {
    return 'thorg.noteEditor.single.select.markdown.all';
  }
}
