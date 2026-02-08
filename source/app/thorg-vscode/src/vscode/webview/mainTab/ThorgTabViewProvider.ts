import { LogSink, OutFactory, ServerBaseUrl, ThorgClientProvider } from '@thorg/core-shared';
import { WindowUtil } from '../../util';
import vscode from 'vscode';
import { WebviewUtils } from '../WebviewUtils';
import { TabThorgMainWebview } from './TabThorgMainWebview';

export class TabShowResult {
  private constructor(
    public readonly wasShown: boolean,
    public readonly reasonWhyNotShown: 'Client-is-not-ready' | undefined,
  ) {}

  static notShownDueToClientNotReady(): TabShowResult {
    return new TabShowResult(false, 'Client-is-not-ready');
  }

  static shown(): TabShowResult {
    return new TabShowResult(true, undefined);
  }
}

export class ThorgTabViewProvider {
  private currentPanel: TabThorgMainWebview | null = null;

  constructor(
    private readonly extensionUri: vscode.Uri,
    private readonly _outFactory: OutFactory,
    private readonly _logSink: LogSink,
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly windowUtil: WindowUtil,
  ) {}

  public createOrShowIfServerIsReady(): TabShowResult {
    // If we haven't created a panel yet, create it first before attempting to reveal.
    if (this.currentPanel === null) {
      // If the thorg server is not ready, yet we cannot create the tab view yet.
      if (!this.thorgClientProvider.isClientReady()) {
        return TabShowResult.notShownDueToClientNotReady();
      }

      // At this point we know the client must be ready, hence we can grab it with direct call.
      const baseUrl = this.thorgClientProvider.getClientOrThrow().baseUrl;
      this.currentPanel = this.createTabThorgMainWebview(baseUrl);
    }
    this.currentPanel.reveal();

    return TabShowResult.shown();
  }

  private createTabThorgMainWebview(serverBaseUrl: ServerBaseUrl) {
    const panel = vscode.window.createWebviewPanel(
      TabThorgMainWebview.viewType,
      'Thorg: React', // Title shown in the panel's tab
      this.windowUtil.getActiveEditorViewColumnOr(vscode.ViewColumn.One),
      {
        ...WebviewUtils.getWebviewOptions(this.extensionUri),

        // For performance to avoid having to reload the webview each time it is hidden.
        // This does cost us (I presume mostly in RAM) as the context is not unloaded.
        retainContextWhenHidden: true,
      }
    );

    return new TabThorgMainWebview(panel, this.extensionUri, this._outFactory, this._logSink, serverBaseUrl, this.windowUtil);
  }
}
