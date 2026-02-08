import * as vscode from 'vscode';
import { WebviewUtils } from '../WebviewUtils';
import { ThorgViewTypes } from '../util/ThorgViewTypes';
import {
  createExtensionMessageHandler,
  createInitializationData,
  ExtensionMessageHandler,
  ThorgTabInitData,
} from '@thorg/vscode-shared';
import { LogSink, OutFactory, ServerBaseUrl } from '@thorg/core-shared';
import { WindowUtil } from '../../util';
import { WebviewLogReceiver } from '../../logging';

/** For TSX main webview go to [ThorgMainWebview](thorg://notes/6357zxu24hmgeu653d8zpaw) */
export class TabThorgMainWebview {
  static readonly viewType = ThorgViewTypes.createViewType('ReactWebview');

  private readonly disposables: vscode.Disposable[] = [];
  private readonly messageHandler: ExtensionMessageHandler;
  private readonly webviewLogReceiver: WebviewLogReceiver;

  constructor(
    private readonly panel: vscode.WebviewPanel,
    private readonly extensionUri: vscode.Uri,
    outFactory: OutFactory,
    logSink: LogSink,
    private readonly serverBaseUrl: ServerBaseUrl,
    private readonly windowUtil: WindowUtil,
  ) {
    // Create initialization data for the tab webview
    const initializationData = createInitializationData<Omit<ThorgTabInitData, 'timestamp' | 'version'>>({
      noteId: undefined, // Could be set based on current active note
      serverBaseUrl: this.serverBaseUrl,
    });

    this.panel.webview.html = WebviewUtils.getHtmlForWebview(
      this.panel.webview,
      this.extensionUri,
      'thorg-bundle.js',
      'React',
      initializationData,
    );

    this.panel.onDidDispose(() => this.dispose(), null, this.disposables);

    // NOTE: Focus information flows via SSE (Server-Sent Events) instead of messages.
    // Message handler receives webview log messages and forwards them to the extension's logging infrastructure.
    this.messageHandler = createExtensionMessageHandler(this.panel.webview, outFactory);
    this.webviewLogReceiver = new WebviewLogReceiver(this.messageHandler, logSink);
  }

  public reveal() {
    this.panel.reveal(this.windowUtil.getActiveEditorViewColumnOrUndefined());
  }

  public dispose() {
    this.panel.dispose();

    // Dispose webview log receiver first (it depends on message handler)
    this.webviewLogReceiver.dispose();
    this.messageHandler.dispose();

    while (this.disposables.length) {
      const x = this.disposables.pop();
      if (x) {
        x.dispose();
      }
    }
  }
}
