import { CollectInMemoryResult, ReadInLogLineUtil, DateRangeUTC, EpochMillis, ReadInHighLevelExceptionInfo } from "@thorg/core";
import { DocNoteIdV2, DocNoteIdV2Util, NoOpOutFactory, Out, OutFactory, SpecialValType, dateToISOButLocal } from "@thorg/core-shared";
import { Eta } from "eta";

export interface SystemInfo {
  thorgVersion: string;
  vscodeVersion: string;
  osVersion: string;
}

export interface ErrorReportFormatter {
  formatAsMarkdown(collectInMemoryResult: CollectInMemoryResult, systemInfo: SystemInfo): string;
}

/**
 * Template for error report in markdown format.
 *
 * -%> - should preserve new lines.
 *
 * Uses Eta templating syntax: <%= it.propertyName -%>
 *
 */
const ERROR_REPORT_TEMPLATE = `
## Error Report 

An error occurred in Thorg that has caused this error report to be shown.

### Conditionally submit an issue

If you believe this is an issue with Thorg and not your environment then please [Submit Git Hub Issue](https://notes.thorg.app/notes/fsiqfbxjwrby10oh77rnkbb/).

### Errors from Log Files

Log Collection Date Range: <%= it.dateRangeFormatted %>

<% it.singleErrors.forEach(function(s){ %>

---

<%= s %>
<% }) %>

---

### System Information

- **Thorg Version**: <%= it.systemInfo.thorgVersion %>

- **VSCode Version**: <%= it.systemInfo.vscodeVersion %>

- **OS**: <%= it.systemInfo.osVersion %>

`;

const SINGLE_ERROR_TEMPLATE = `
#### <%= it.message %><% if (it.exceptionChain) { %>

##### Exception chain messages
<%= it.exceptionChain %>
<% } %>

<% if (it.docNoteIds.length > 0) { -%>

##### Related documentation:
<%= it.docNoteIds.map(function(link){ return '- ' + link; }).join("\\n") %>

<% } -%>

##### Full log line
<details>
<summary>Full Log Line - JSON</summary>

##### Full JSON of error:

\`\`\`json
<%= it.json %>

\`\`\`

</details>

`;

interface SingleLogError {
  message: string;
  json: string;
  docNoteIds: string[];
  exceptionChain?: string;
}

export class ErrorReportFormatterVSC implements ErrorReportFormatter {
  private readonly eta: Eta;
  private readonly out: Out;

  constructor(
    private readonly outFactory: OutFactory,
  ) {
    this.out = this.outFactory.getOutForClass('ErrorReportFormatterVSC');
    // Disable autoEscape since we're generating markdown, not HTML
    this.eta = new Eta({autoEscape: false});
  }

  formatAsMarkdown(collectInMemoryResult: CollectInMemoryResult, systemInfo: SystemInfo): string {
    const singleErrors = collectInMemoryResult.lines
      .map(l => {
          // Collect doc note IDs from log line
          const docNoteIds = ReadInLogLineUtil.collectDocNoteIds(l, this.out);

          // Format as markdown links
          const docNoteLinks = docNoteIds.map(docId =>
            DocNoteIdV2Util.formatAsMarkdownLink(docId)
          );

          // Collect exception info from log line
          const exceptionInfos = ReadInLogLineUtil.collectExceptionInfo(l, this.out);

          // Format exception chain if available
          let exceptionChain: string | undefined;
          if (exceptionInfos.length > 0) {
            exceptionChain = this.formatExceptionChain(exceptionInfos[0]);

            // Also collect doc notes from exception values (including causes)
            const exceptionDocNotes = this.collectDocNotesFromExceptionChain(exceptionInfos[0]);
            // Merge and deduplicate with existing doc notes
            for (const docNote of exceptionDocNotes) {
              if (!docNoteLinks.some(link => link.includes(docNote.noteId))) {
                docNoteLinks.push(DocNoteIdV2Util.formatAsMarkdownLink(docNote));
              }
            }
          }

          return {
            message: l.message,
            json: JSON.stringify(l, null, 2),
            docNoteIds: docNoteLinks,
            exceptionChain
          };
        }
      ).map(l =>
        this.eta.renderString(SINGLE_ERROR_TEMPLATE, l)
      );

    // Format date range for display
    const dateRangeFormatted = this.formatDateRange(collectInMemoryResult.dateRange);

    return this.eta.renderString(ERROR_REPORT_TEMPLATE, {singleErrors, systemInfo, dateRangeFormatted});
  }

  /**
   * Formats a DateRangeUTC for human-readable display in local timezone.
   *
   * @param dateRange The date range to format
   * @returns Formatted string like "2025-11-20T10:30:45.000+00:00 to 2025-11-20T12:45:00.000+00:00"
   */
  private formatDateRange(dateRange: DateRangeUTC): string {
    const startFormatted = dateToISOButLocal(dateRange.startMillis.toDate());
    const endFormatted = dateToISOButLocal(dateRange.endMillis.toDate());

    return `${startFormatted} to ${endFormatted}`;
  }

  /**
   * Formats an exception chain as markdown for error report display.
   *
   * Format (each line prefixed with > for quote block):
   * > <SimpleClassName>: <Message line 1>
   * > <message line 2>
   * > ...
   *
   * > <CauseSimpleClassName>: <CauseMessage>
   *
   * @param info - The exception info with potential cause chain
   * @returns Formatted markdown string
   */
  private formatExceptionChain(info: ReadInHighLevelExceptionInfo): string {
    const blocks: string[] = [];

    let current: ReadInHighLevelExceptionInfo | undefined = info;

    while (current) {
      const formattedClass = current.simpleClassName || 'Exception';
      const fullMessage = `${formattedClass}: ${current.message}`;

      // Prefix each line with > for markdown quote block
      const quotedMessage = fullMessage
        .split('\n')
        .map(line => `> ${line}`)
        .join('\n');

      blocks.push(quotedMessage);
      current = current.cause;
    }

    return blocks.join('\n\n');
  }

  /**
   * Recursively collects DocNoteIdV2 from exception chain values.
   *
   * Walks through the exception cause chain and extracts all doc note IDs
   * from the values array at each level.
   *
   * @param info - The exception info with potential cause chain
   * @returns Array of DocNoteIdV2 objects found in the exception chain
   */
  private collectDocNotesFromExceptionChain(info: ReadInHighLevelExceptionInfo): DocNoteIdV2[] {
    const result: DocNoteIdV2[] = [];

    let current: ReadInHighLevelExceptionInfo | undefined = info;
    while (current) {
      for (const val of current.values) {
        if (this.isDocNoteType(val)) {
          const docNote = val.value as DocNoteIdV2;
          result.push(docNote);
        }
      }
      current = current.cause;
    }

    return result;
  }

  /**
   * Checks if a ReadInVal is a doc note type.
   *
   * @param val - The value to check
   * @returns true if the value is CLIENT_DOC_NOTE_ID or SERVER_DOC_NOTE_ID
   */
  private isDocNoteType(val: { type: string }): boolean {
    return val.type === SpecialValType.Client.DOC_NOTE_ID
      || val.type === SpecialValType.Server.DOC_NOTE_ID;
  }
}