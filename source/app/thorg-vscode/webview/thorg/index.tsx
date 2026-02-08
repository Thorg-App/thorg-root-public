import React from 'react';
import ReactDOM from 'react-dom/client'; // For React 18+
import { ThorgMainWebview, useApplyThemeVariables, PreSetThemes, VSCodeThemeResolver } from '@thorg/presentation';
import { InitDataProvider } from './context/InitDataContext';
import { ThorgServerClientProvider, useThorgServerClient } from './context/ThorgServerClientContext';
import { ThorgSSEClientProvider, useThorgSSEClient } from './context/ThorgSSEClientContext';
import {
  AllowAllLogLevelProvider,
  ClientLogOrigin,
  LogEntryFactory,
  NoThrowLogSinkDecorator,
  Out,
  OutFactory,
  OutGeneral,
  Val,
  ValType,
} from '@thorg/core-shared';
import { WebviewLogSink } from '@thorg/vscode-shared';

// VSCode API type declaration (standard webview pattern)
declare function acquireVsCodeApi(): {
  postMessage(message: unknown): void;
  getState(): unknown;
  setState(state: unknown): void;
};

const App = ({ outFactory }: { outFactory: OutFactory }) => {
  useApplyThemeVariables(PreSetThemes.Craft);
  const { thorgServerClient } = useThorgServerClient();
  const { thorgSSEClient } = useThorgSSEClient();

  return (
    <div
      style={{
        fontFamily: 'var(--thorg-typo-font-family)',
        color: 'var(--thorg-core-text-color)',
        height: '100%',
        display: 'flex',
        flexDirection: 'column',
      }}
    >
      <ThorgMainWebview
        thorgServerClient={thorgServerClient}
        thorgSSEClient={thorgSSEClient}
        outFactory={outFactory}
      />
    </div>
  );
};

// Acquire VSCode API and create webview logging infrastructure
const vscodeApi = acquireVsCodeApi();
const webviewLogSink = NoThrowLogSinkDecorator.wrap(new WebviewLogSink(vscodeApi));

// Create a simple OutFactory that routes logs to the extension
const logEntryFactory = new LogEntryFactory(ClientLogOrigin.WEBVIEW_MAIN);
const logLevelProvider = new AllowAllLogLevelProvider();
const webviewOutFactory: OutFactory = {
  getOutForClass(className: string): Out {
    return new OutGeneral(className, webviewLogSink, logLevelProvider, logEntryFactory);
  },
};

const rootElement = document.getElementById('root');
if (rootElement) {
  // Resolve and log the current VSCode theme CSS variable values
  const resolvedThemeOut = webviewOutFactory.getOutForClass('VSCodeThemeResolver');
  const resolvedTheme = VSCodeThemeResolver.resolveVSCodeTheme();
  resolvedThemeOut.infoNoWaiting(
    'Resolved VSCode theme',
    new Val(resolvedTheme, ValType.RESOLVED_VSCODE_THEME)
  );

  const root = ReactDOM.createRoot(rootElement);
  root.render(
    <React.StrictMode>
      <InitDataProvider outFactory={webviewOutFactory}>
        <ThorgServerClientProvider outFactory={webviewOutFactory}>
          <ThorgSSEClientProvider>
            <App outFactory={webviewOutFactory} />
          </ThorgSSEClientProvider>
        </ThorgServerClientProvider>
      </InitDataProvider>
    </React.StrictMode>
  );
} else {
  // This error will appear in the webview's developer console if #root is missing
  console.error("Webview React App Error: Failed to find the root element with id 'root'.");
  // Optionally, provide a visual fallback if React fails to mount
  document.body.innerHTML =
    '<div style="color: red; padding: 20px;">Error: Could not find root element for React.</div>';
}
