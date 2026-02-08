import { QuickSearchInSubtreeBase } from './QuickSearchInSubtreeBase';
import { QuickSearchProvider } from '../../../../search';
import { EditorState, OutFactory, SearchNotesRequestOptionalFields } from '@thorg/core-shared';
import { ConfigManagerL1, PlaceHolder1Val, UserMessageFactory } from '@thorg/core';
import { QuickPickFormatter } from '../../../../userIO';
import { ThorgClientProvider } from '@thorg/core-shared';

/**
 * [Quick Search In Subtree of Current Note](thorg://notes/204kbxavabzre3vkydtnapi)
 *
 * @AnchorPoint("anchor_point.G6WXJZfRhtzrZ6OGsiVc819k")
 *  */
export class QuickSearchInSubtreeAllCommand extends QuickSearchInSubtreeBase {
  constructor(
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
    return 'thorg.search.quick.in-subtree.all';
  }

  protected getPlaceholderTemplate(): PlaceHolder1Val {
    return new PlaceHolder1Val(`Search within subtree of【`, `】`);
  }

  protected getAdditionalSearchParams(): SearchNotesRequestOptionalFields {
    return {};
  }
}
