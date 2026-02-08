import { OutFactory, ThorgServerClient, ThorgSSEClient } from '@thorg/core-shared';

/**
 * Props for ThorgMainWebview component.
 *
 * NOTE: Focus information flows via SSE (Server-Sent Events) from the server.
 * The webview receives `noteInFocus` SSE events with `noteId` directly.
 */
export interface ThorgMainWebviewProps {
  thorgServerClient: ThorgServerClient | null;
  thorgSSEClient: ThorgSSEClient | null;
  outFactory: OutFactory;
}
