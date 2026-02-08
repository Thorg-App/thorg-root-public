import { DocNoteIdV2, DocNoteIdV2Util } from './DocNoteId';

/**
 * Note DO NOT instantiate this class directly use the following instead:
 * ${THORG_VSCODE_ROOT}/thorg-core-ts/src/core/userIO/UserMessageFactory.ts
 * */
export class UserMessage {
  constructor(
    readonly message: string,
    readonly docNoteIdV2s: DocNoteIdV2[]
  ) {
  }

  getFormattedMessage(): string {
    let finalMessage: string = ""

    if (this.docNoteIdV2s.length > 0) {
      finalMessage += "Relevant doc:[ "
      finalMessage += this.docNoteIdV2s.map(id => DocNoteIdV2Util.formatAsMarkdownLink(id)).join(", ");
      finalMessage += "] Message: \n";
    }

    finalMessage += this.message;

    return finalMessage;
  }
}
