import { QuickSearchInSubtreeBase } from './QuickSearchInSubtreeBase';
import { QuickSearchProvider } from '../../../../search';
import {
  EditorState,
  OutFactory,
  SearchNotesRequestOptionalFields,
  ThorgClientProvider,
} from '@thorg/core-shared';
import { ConfigManagerL1, PlaceHolder1Val, UserMessageFactory } from '@thorg/core';
import { SinceTimeFilterCommandData } from '../../../../startup';
import { QuickPickFormatter } from '../../../../userIO';

export class QuickSearchInSubtreeSinceFilteredCommand extends QuickSearchInSubtreeBase {
  constructor(
    private readonly commandData: SinceTimeFilterCommandData,
    searchProvider: QuickSearchProvider,
    thorgClientProvider: ThorgClientProvider,
    editorState: EditorState,
    quickPickFormatter: QuickPickFormatter,
    configManager: ConfigManagerL1,
    userMessageFactory: UserMessageFactory,
    outFactory: OutFactory
  ) {
    super(
      searchProvider,
      thorgClientProvider,
      editorState,
      quickPickFormatter,
      configManager,
      userMessageFactory,
      outFactory
    );
  }

  get id(): string {
    return this.commandData.commandId;
  }

  protected getPlaceholderTemplate(): PlaceHolder1Val {
    return new PlaceHolder1Val(`Search within subtree of【`, `】(${this.commandData.displaySuffix})`);
  }

  protected getAdditionalSearchParams(): SearchNotesRequestOptionalFields {
    return this.commandData.dateFilter;
  }
}
