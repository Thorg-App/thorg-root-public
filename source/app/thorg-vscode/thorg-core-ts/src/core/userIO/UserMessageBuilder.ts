import { UserMessage, Val, DocNoteIdV2, ValError } from '@thorg/core-shared';

/**
 * UserMessageBuilder is the layer where we can reach out to
 * grab the note titles for the doc note ids.
 *
 * TODO: Consider moving this implementation up to thorg-core-shared as how we get
 * note titles will be different in web, interface can remain in shared level. */
export class UserMessageBuilder {
  /**
   * There should be minimal usage of this, most of the messages should have
   * some documentation to go along with it. */
  withoutDocNotesWithError(msg: string, error: any): UserMessage {
    const userStringFromError = new ValError(error).toUserString();

    return new UserMessage(msg + ' Cause: ' + userStringFromError, []);
  }

  withoutDocNotes(message: string): UserMessage {
    return new UserMessage(message, []);
  }

  withDocNotes(message: string, docNoteIdV2s: DocNoteIdV2[]): UserMessage {
    return new UserMessage(message, docNoteIdV2s);
  }

  from(userMessageRequest: UserMessageRequest): UserMessage {
    // TODO/TK: do process the 'error' object.
    return this.withDocNotes(userMessageRequest.message, userMessageRequest.docNoteIdV2s ?? []);
  }
}

interface UserMessageRequest {
  message: string;
  docNoteIdV2s?: DocNoteIdV2[];
  values?: Val[];
  error?: any;
}
