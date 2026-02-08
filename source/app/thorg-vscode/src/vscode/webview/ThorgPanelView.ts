import * as vscode from 'vscode';
import { WebviewUtils } from './WebviewUtils';
import { ThorgViewTypes } from './util/ThorgViewTypes';
import {
  createExtensionMessageHandler,
  ThorgPanelInitData,
  createInitializationData,
  ExtensionMessageHandler,
} from '@thorg/vscode-shared';
import { OutFactory, ServerBaseUrl } from '@thorg/core-shared';

/**
 * !NOT USED! this isn't being registered right now, leaving this in for now
 * as maybe we end up wanting to put a panel in sooner than later.
 *
 * VSCode webview panel that displays a React-based UI in the bottom panel area.
 *
 * This panel appears alongside Terminal, Problems, and Output in VSCode's bottom panel.
 * It implements the WebviewViewProvider pattern with singleton management to ensure
 * only one instance exists per extension activation.
 *
 * **Key Features:**
 * - Lazy loading: Content created only when panel becomes visible
 * - State persistence: Retains context when hidden via `retainContextWhenHidden`
 * - Security: Uses CSP headers and safe resource loading
 * - Visibility tracking: Provides `isVisible()` method and change events
 *
 * **Usage:**
 * 1. Register during extension activation: `ThorgPanelView.registerAsSingleton(context)`
 * 2. Panel appears in VSCode's bottom panel area as "Thorg Panel"
 * 3. Focus via command: `vscode.commands.executeCommand('thorgPanelView.focus')`
 *
 * @see https://code.visualstudio.com/api/references/vscode-api#WebviewViewProvider
 */
export class ThorgPanelView implements vscode.WebviewViewProvider {
  /** ViewType ID that must match package.json views configuration */
  public static readonly viewType = ThorgViewTypes.createViewType('PanelView');

  private static _instance?: ThorgPanelView;
  private _view?: vscode.WebviewView;
  private _disposables: vscode.Disposable[] = [];
  /** Message handler kept for logging infrastructure (future use) */
  private _messageHandler: ExtensionMessageHandler | null = null;
  private _outFactory: OutFactory;

  constructor(
    private readonly _serverBaseUrl: ServerBaseUrl,
    private readonly _extensionUri: vscode.Uri,
    outFactory: OutFactory
  ) {
    this._outFactory = outFactory;
  }

  public static wasRegistered(): boolean {
    return ThorgPanelView._instance !== undefined;
  }

  /**
   * Registers the webview panel provider with VSCode (singleton pattern).
   *
   * Call this once during extension activation to make the panel available.
   * Subsequent calls return the existing instance without re-registering.
   *
   * @param context Extension context for lifecycle management
   * @param outFactory OutFactory for message handling (logging infrastructure)
   * @returns The registered panel view instance
   */
  public static registerAsSingleton(
    serverBaseUrl: ServerBaseUrl,
    context: vscode.ExtensionContext,
    outFactory: OutFactory
  ): ThorgPanelView {
    // Check and return immediately - no side effects yet
    if (ThorgPanelView._instance) {
      return ThorgPanelView._instance;
    }

    // Only create and register if no instance exists
    const instance = new ThorgPanelView(serverBaseUrl, context.extensionUri, outFactory);

    const providerRegistration = vscode.window.registerWebviewViewProvider(ThorgPanelView.viewType, instance, {
      webviewOptions: {
        retainContextWhenHidden: true,
      },
    });

    context.subscriptions.push(providerRegistration);

    // Set instance only after successful registration
    ThorgPanelView._instance = instance;
    return instance;
  }

  /**
   * Gets the singleton instance if it exists.
   * @returns The panel instance or undefined if not yet registered
   */
  public static getInstance(): ThorgPanelView | undefined {
    return ThorgPanelView._instance;
  }

  /**
   * Checks if the panel is currently visible to the user.
   * @returns true if visible, false if hidden or not yet created
   */
  public isVisible(): boolean {
    return this._view?.visible === true;
  }

  /**
   * VSCode calls this when the panel needs to be rendered.
   *
   * This happens when:
   * - User opens the bottom panel area and this view is selected
   * - Panel regains focus after being hidden
   * - `thorgPanelView.focus` command is executed
   *
   * Sets up the webview HTML content and event handlers.
   */
  public resolveWebviewView(
    webviewView: vscode.WebviewView,
    _context: vscode.WebviewViewResolveContext,
    _token: vscode.CancellationToken
  ) {
    this._view = webviewView;

    webviewView.webview.options = WebviewUtils.getWebviewOptions(this._extensionUri);

    // Create initialization data for the panel webview
    const initializationData = createInitializationData<Omit<ThorgPanelInitData, 'timestamp' | 'version'>>({
      panelConfig: {
        // Panel-specific configuration can be added here
        theme: 'vscode',
      },
      serverBaseUrl: this._serverBaseUrl,
    });

    webviewView.webview.html = WebviewUtils.getHtmlForWebview(
      webviewView.webview,
      this._extensionUri,
      'thorg-bundle.js',
      'Thorg Panel',
      initializationData
    );

    // Listen for visibility changes
    this._disposables.push(
      webviewView.onDidChangeVisibility(() => {
        // Visibility change handled - panel is now: webviewView.visible
      })
    );

    // NOTE: Focus information now flows via SSE (Server-Sent Events) instead of messages.
    // Message handler kept for logging infrastructure (future use).
    if (this._outFactory) {
      this._messageHandler = createExtensionMessageHandler(webviewView.webview, this._outFactory);
    }

    // Handle view disposal
    webviewView.onDidDispose(() => {
      this.dispose();
    });
  }

  /**
   * Cleans up resources when the panel is disposed.
   *
   * Clears the singleton instance and disposes all event listeners
   * to prevent memory leaks.
   */
  public dispose(): void {
    ThorgPanelView._instance = undefined;

    // Dispose message handler (kept for logging infrastructure)
    if (this._messageHandler) {
      this._messageHandler.dispose();
      this._messageHandler = null;
    }

    while (this._disposables.length) {
      const disposable = this._disposables.pop();
      if (disposable) {
        disposable.dispose();
      }
    }
  }
}
