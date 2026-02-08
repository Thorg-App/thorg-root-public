import { describe, it, expect, beforeEach, vi } from 'vitest';
import * as vscode from 'vscode';
import { ThorgActiveEditorInteractionEventHandler, ActiveEditorInteractionEventHandler } from './ActiveEditorInteractionEventHandler';

import {
  ThorgServerClient,
  Out,
  VisitAction,
  ThorgClientProvider,
  OutFactory,
} from '@thorg/core-shared';

let mockClientProvider: ThorgClientProvider;
let mockServerClient: ThorgServerClient;
let mockOut: Out;
let mockOutFactory: OutFactory;

describe('ThorgActiveEditorInteractionEventHandler', () => {
  let interactionHandler: ActiveEditorInteractionEventHandler;
  let mockTextEditor: vscode.TextEditor;
  let mockDocument: vscode.TextDocument;

  beforeEach(() => {
    vi.clearAllMocks();

    mockOut = {
      debugNoWaiting: vi.fn(),
      errorNoWaiting: vi.fn(),
    } as any as Out;

    mockOutFactory = {
      getOutForClass: vi.fn(() => {
        return mockOut;
      }),
    } as any as OutFactory;

    mockServerClient = {
      enqueueVisitEventByNotePath: vi.fn().mockResolvedValue(undefined),
    } as any as ThorgServerClient;

    mockClientProvider = {
      getClient: vi.fn(() => {
        return Promise.resolve(mockServerClient);
      }),
    } as any as ThorgClientProvider;

    mockDocument = {
      uri: { fsPath: '/path/to/test.md' },
    } as vscode.TextDocument;

    mockTextEditor = {
      document: mockDocument,
    } as vscode.TextEditor;

    interactionHandler = new ThorgActiveEditorInteractionEventHandler(mockClientProvider, mockOutFactory);
  });

  describe('handleInteraction', () => {
    it('should send visit event for any file path (server determines if note)', async () => {
      await interactionHandler.handleInteraction(mockTextEditor);
      await new Promise((resolve) => setTimeout(resolve, 10));

      expect(mockServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledWith({
        notePath: '/path/to/test.md',
        action: VisitAction.FOCUS,
        timestampMillisSinceEpoch: expect.any(Number),
      });
    });

    it('should send visit event even for non-markdown files', async () => {
      const tsDocument = {
        uri: { fsPath: '/path/to/code.ts' },
      } as vscode.TextDocument;

      const tsEditor = {
        document: tsDocument,
      } as vscode.TextEditor;

      await interactionHandler.handleInteraction(tsEditor);
      await new Promise((resolve) => setTimeout(resolve, 10));

      expect(mockServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledWith({
        notePath: '/path/to/code.ts',
        action: VisitAction.FOCUS,
        timestampMillisSinceEpoch: expect.any(Number),
      });
    });

    it('should throttle rapid calls to same file', async () => {
      // First call should go through
      await interactionHandler.handleInteraction(mockTextEditor);
      await new Promise((resolve) => setTimeout(resolve, 10));
      expect(mockServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledTimes(1);

      // Second immediate call should be throttled
      await interactionHandler.handleInteraction(mockTextEditor);
      await new Promise((resolve) => setTimeout(resolve, 10));
      expect(mockServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledTimes(1);
    });

    it('should handle server errors gracefully', async () => {
      const serverError = new Error('Server error');
      mockServerClient.enqueueVisitEventByNotePath = vi.fn().mockRejectedValue(serverError);

      await interactionHandler.handleInteraction(mockTextEditor);
      await new Promise((resolve) => setTimeout(resolve, 50));

      expect(mockOut.errorNoWaiting).toHaveBeenCalledWith(
        'Failed to record FOCUS event to server',
        expect.objectContaining({
          value: '/path/to/test.md',
        }),
        expect.objectContaining({
          error: serverError,
        })
      );
    });

    it('should capture timestamp at start of interaction handling', async () => {
      const beforeTimestamp = Date.now();

      await interactionHandler.handleInteraction(mockTextEditor);
      await new Promise((resolve) => setTimeout(resolve, 10));

      const afterTimestamp = Date.now();

      expect(mockServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledWith(
        expect.objectContaining({
          timestampMillisSinceEpoch: expect.any(Number),
        })
      );

      const call = (mockServerClient.enqueueVisitEventByNotePath as any).mock.calls[0][0];
      expect(call.timestampMillisSinceEpoch).toBeGreaterThanOrEqual(beforeTimestamp);
      expect(call.timestampMillisSinceEpoch).toBeLessThanOrEqual(afterTimestamp);
    });
  });
});
