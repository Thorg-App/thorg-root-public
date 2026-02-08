import * as vscode from 'vscode';
import * as crypto from 'crypto';
import { WebviewInitData, createInitializationDataScript } from '@thorg/vscode-shared';

/**
 * Shared utilities for webview panels to reduce code duplication
 */
export class WebviewUtils {
  /**
   * Generate a nonce for Content Security Policy
   */
  static getNonce(): string {
    return crypto.randomBytes(16).toString('base64');
  }

  /**
   * Generate HTML content for a webview with proper CSP and script loading
   */
  static getHtmlForWebview(
    webview: vscode.Webview,
    extensionUri: vscode.Uri,
    scriptFileName: string,
    title: string,
    initializationData?: WebviewInitData
  ): string {
    const scriptPathOnDisk = vscode.Uri.joinPath(extensionUri, 'dist', 'webview', scriptFileName);
    const scriptUri = webview.asWebviewUri(scriptPathOnDisk);
    const nonce = WebviewUtils.getNonce();

    // Generate initialization data script if provided
    const initDataScript = initializationData ? createInitializationDataScript(initializationData) : '';

    return `<!DOCTYPE html>
      <html lang="en">
      <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <meta http-equiv="Content-Security-Policy" content="
          default-src 'none';
          style-src ${webview.cspSource} 'unsafe-inline'; 
          img-src ${webview.cspSource} https: data:;
          script-src 'nonce-${nonce}';
          connect-src ${webview.cspSource} http://localhost:* https://localhost:*; 
          font-src ${webview.cspSource};
        ">
        <title>${title}</title>
        <style>
          html, body {
            height: 100%;
            margin: 0;
            padding: 0;
            overflow: hidden;
          }
          #root {
            height: 100%;
          }
        </style>
      </head>
      <body>
        <div id="root"></div>
        ${initDataScript}
        <script nonce="${nonce}" src="${scriptUri}"></script>
      </body>
      </html>`;
  }

  /**
   * Common webview options for consistent configuration
   */
  static getWebviewOptions(extensionUri: vscode.Uri): vscode.WebviewOptions {
    return {
      enableScripts: true,
      localResourceRoots: [vscode.Uri.joinPath(extensionUri, 'dist', 'webview')],
    };
  }
}
