import {
  MarkdownEditorThorgServerClient,
  MarkdownNativeEditorChangeApiRequest,
  MarkdownThorgWYSIWYGEditorChangeApiRequest,
  NativeEditorChangeApiResponse,
  WebviewEditorChangeApiResponse,
  WikiLinkAutoCompleteApiRequest,
  WikiLinkAutoCompleteApiResponse,
} from '../MarkdownEditorThorgServerClient';
import { ThorgServerClientL0 } from './ThorgServerClientImpl';

/** Implementation of markdown editor synchronization client. */
export class MarkdownEditorThorgServerClientImpl implements MarkdownEditorThorgServerClient {
  constructor(private readonly l0Client: ThorgServerClientL0) {}

  async sendChangeFromNative(
    request: MarkdownNativeEditorChangeApiRequest
  ): Promise<NativeEditorChangeApiResponse> {
    return await this.l0Client.postCallWithRequest<NativeEditorChangeApiResponse>(
      'vsc/api/per-view/active-markdown-editor/change-from-native',
      request
    );
  }

  async sendChangeFromWebview(
    request: MarkdownThorgWYSIWYGEditorChangeApiRequest
  ): Promise<WebviewEditorChangeApiResponse> {
    return await this.l0Client.postCallWithRequest<WebviewEditorChangeApiResponse>(
      'vsc/api/per-view/active-markdown-editor/change-from-webview',
      request
    );
  }

  async getWikiLinkAutoCompletions(
    request: WikiLinkAutoCompleteApiRequest
  ): Promise<WikiLinkAutoCompleteApiResponse> {
    return await this.l0Client.postCallWithRequest<WikiLinkAutoCompleteApiResponse>(
      'vsc/api/per-view/active-markdown-editor/auto-complete',
      request
    );
  }
}
