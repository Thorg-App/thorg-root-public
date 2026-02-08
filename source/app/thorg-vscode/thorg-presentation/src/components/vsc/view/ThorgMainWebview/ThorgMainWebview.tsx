import React, { useState, useEffect, useMemo } from 'react';
import { ThorgMainWebviewProps } from './ThorgMainWebview.types';
import { ThorgResizable } from '../../../common/resizable';
import { ReactFlowPoc } from '../../../ReactFlow';
import {
  GraphVisualizationApiReply,
  GraphVisualizationRequest,
  SseEventTypeValues,
  NoteInFocusSseEvent,
} from '@thorg/core-shared';
import { StatusPanel } from 'thorg_thorg-react-primitives';
import styles from './ThorgMainWebview.module.css';
import { useHeartbeat } from '../../../../hooks';

/** State for SSE-received focus events (the canonical focus source). */
interface FocusState {
  noteId: string;
  previousNoteId: string | null;
  receivedAt: number;
}

/**
 * [ThorgMainWebview](thorg://notes/6357zxu24hmgeu653d8zpaw)
 *
 * Main view component for Thorg application.
 * Provides a resizable layout with React Flow visualization and future widget areas.
 *
 * Focus information flows via SSE (Server-Sent Events) from the server.
 * On webview open, shows "Waiting for focus events..." until user changes focus.
 *
 * Layout structure:
 * - Top panel (70%): Contains React Flow graph visualization
 * - Bottom panel (30%): Contains focus state display
 *
 * @example
 * ```tsx
 * <ThorgMainWebview thorgServerClient={client} thorgSSEClient={sseClient} outFactory={outFactory} />
 * ```
 *
 * @AnchorPoint("anchor_point.cT2cD4zdtZhrwwMtPnpiXKT9.E")
 */
export const ThorgMainWebview: React.FC<ThorgMainWebviewProps> = ({ thorgServerClient, thorgSSEClient, outFactory }) => {
  const [graphData, setGraphData] = useState<GraphVisualizationApiReply | null>(null);
  const [isLoadingGraph, setIsLoadingGraph] = useState<boolean>(false);
  const [graphError, setGraphError] = useState<string | null>(null);
  const [focusState, setFocusState] = useState<FocusState | null>(null);

  // Create Out instance for this component (stable across renders)
  const out = useMemo(() => outFactory.getOutForClass('ThorgMainWebview'), [outFactory]);

  // Log when component mounts (example usage of webview logging)
  useEffect(() => {
    out.infoNoWaiting('ThorgMainWebview mounted');
  }, [out]);

  // Heartbeat: logs every minute to confirm webview is alive
  useHeartbeat(out);

  const minSizePercent = 7;

  // Memoize graph visualization request based on SSE focus state
  const graphRequest = useMemo((): GraphVisualizationRequest | null => {
    if (!focusState?.noteId) {
      return null;
    }

    return {
      origins: [
        {
          noteId: focusState.noteId,
          journeyDepths: {},
        },
      ],
    };
  }, [focusState?.noteId]);

  // Fetch graph data when focus changes
  useEffect(() => {
    const fetchGraphData = async () => {
      if (!thorgServerClient || !graphRequest) {
        console.log('[THORG][VIEW] client or graphRequest not available, skipping graph fetch');
        setGraphData(null);
        setGraphError(null);
        return;
      }

      setIsLoadingGraph(true);
      setGraphError(null);

      try {
        console.log('[THORG][VIEW] attempting graph fetch, request=' + JSON.stringify(graphRequest));

        const fetchedGraphData = await thorgServerClient.getGraphVisualizationData(graphRequest);
        setGraphData(fetchedGraphData);
      } catch (error) {
        console.error('[THORG][VIEW] Failed to fetch graph data:', error);
        setGraphData(null);
        setGraphError(error instanceof Error ? error.message : 'Failed to fetch graph data');
      } finally {
        setIsLoadingGraph(false);
      }
    };

    fetchGraphData();
  }, [thorgServerClient, graphRequest]);

  // Connect to SSE stream for focus events (the canonical focus source)
  useEffect(() => {
    if (!thorgSSEClient) {
      console.log('[THORG][VIEW][SSE] thorgSSEClient is null, skipping SSE connection');
      return;
    }

    console.log('[THORG][VIEW][SSE] Connecting to SSE stream...');
    const connection = thorgSSEClient.connectToMainWebviewStream(
      {
        [SseEventTypeValues.NOTE_IN_FOCUS]: (event: NoteInFocusSseEvent) => {
          console.log('[THORG][VIEW][SSE] Received noteInFocus event:', JSON.stringify(event));
          setFocusState({
            noteId: event.noteId,
            // Convert Nullable<string> (includes undefined) to string | null
            previousNoteId: event.previousNoteId ?? null,
            receivedAt: Date.now(),
          });
        },
      },
      {
        onConnected: () => {
          console.log('[THORG][VIEW][SSE] SSE connection confirmed ready');
        },
      }
    );

    return () => {
      console.log('[THORG][VIEW][SSE] Closing SSE connection');
      connection.close();
    };
  }, [thorgSSEClient]);

  return (
    <div className={styles.thorgViewOuterDiv}>
      <div className={styles.thorgViewInnerDiv} style={{ borderColor: 'var(--thorg-core-border-color)' }}>
        <ThorgResizable.Group direction="vertical" autoSaveId="thorg-app-layout">
          <ThorgResizable.Panel initialSizePercent={70} minSizePercent={minSizePercent}>
            {!focusState?.noteId ? (
              <StatusPanel>Waiting for focus events...</StatusPanel>
            ) : graphError ? (
              <StatusPanel variant="error">Error loading graph: {graphError}</StatusPanel>
            ) : (
              <ReactFlowPoc graphData={graphData || undefined} isLoading={isLoadingGraph} />
            )}
          </ThorgResizable.Panel>

          <ThorgResizable.Handle />
          <ThorgResizable.Panel initialSizePercent={30} minSizePercent={minSizePercent}>
            <div className={styles.panelContent}>
              <h3>Current Note</h3>
              {focusState ? (
                <>
                  <p>
                    <strong>Note ID:</strong> {focusState.noteId}
                  </p>
                  {focusState.previousNoteId && (
                    <p>
                      <strong>Previous:</strong> {focusState.previousNoteId}
                    </p>
                  )}
                  <p>
                    <strong>Received:</strong> {new Date(focusState.receivedAt).toLocaleTimeString()}
                  </p>
                </>
              ) : (
                <p>Waiting for focus events...</p>
              )}
            </div>
          </ThorgResizable.Panel>
          <ThorgResizable.Handle />
        </ThorgResizable.Group>
      </div>
    </div>
  );
};
