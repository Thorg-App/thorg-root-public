import { describe, it, expect, beforeEach, vi } from 'vitest';
import { FocusNoteChangeHandlerSendToServer } from './FocusNoteChangeHandlerSendToServer';
import {
  ThorgServerClient,
  OutFactory,
  Out,
  VisitAction,
  ThorgClientProvider,
} from '@thorg/core-shared';
import { TestPaths } from '@thorg/core';

describe('FocusNoteChangeHandlerSendToServer', () => {
  let handler: FocusNoteChangeHandlerSendToServer;
  let mockThorgServerClient: ThorgServerClient;
  let mockOutFactory: OutFactory;
  let mockOut: Out;

  beforeEach(() => {
    // Create mock objects
    mockOut = {
      errorNoWaiting: vi.fn(),
      debugNoWaiting: vi.fn(),
    } as any;

    mockOutFactory = {
      getOutForClass: vi.fn().mockReturnValue(mockOut),
    } as any;

    mockThorgServerClient = {
      enqueueVisitEventByNotePath: vi.fn().mockResolvedValue(undefined),
    } as any;

    const mockClientProvider = {
      getClient: vi.fn(() => {
        return Promise.resolve(mockThorgServerClient);
      }),
    } as any as ThorgClientProvider;

    // Create instance under test
    handler = new FocusNoteChangeHandlerSendToServer(mockClientProvider, mockOutFactory);
  });

  describe('constructor', () => {
    it('should initialize handler with correct name', () => {
      expect(handler.handlerName).toBe('FocusNoteChangeHandlerSendToServer');
    });

    it('should get Out instance from OutFactory', () => {
      expect(mockOutFactory.getOutForClass).toHaveBeenCalledWith('FocusNoteChangeHandlerSendToServer');
    });
  });

  describe('handleFocusChange', () => {
    const testNotePath = TestPaths.custom('path', 'to', 'note');

    describe('when focusing on a note', () => {
      it('should send FOCUS event to server', async () => {
        // GIVEN
        const notePath = testNotePath;

        // WHEN
        await handler.handleFocusChange(notePath);

        // THEN
        expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledWith({
          notePath: testNotePath,
          action: VisitAction.FOCUS,
          timestampMillisSinceEpoch: expect.any(Number),
        });
      });

      it('should update lastNotifiedNotePath', async () => {
        // GIVEN
        const notePath = testNotePath;

        // WHEN
        await handler.handleFocusChange(notePath);

        // THEN - verify by checking behavior when switching to null
        await handler.handleFocusChange(null);
        expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledWith({
          notePath: testNotePath,
          action: VisitAction.UNFOCUS,
          timestampMillisSinceEpoch: expect.any(Number),
        });
      });

      it('should handle server errors gracefully', async () => {
        // GIVEN
        const serverError = new Error('Server connection failed');
        mockThorgServerClient.enqueueVisitEventByNotePath = vi.fn().mockRejectedValue(serverError);
        const notePath = testNotePath;

        // WHEN
        await handler.handleFocusChange(notePath);

        // THEN - wait a bit for the catch block to execute
        await new Promise((resolve) => setTimeout(resolve, 10));
        expect(mockOut.errorNoWaiting).toHaveBeenCalledWith(
          'Failed to record FOCUS event to server',
          expect.any(Object)
        );
      });
    });

    describe('when unfocusing (switching to null)', () => {
      it('should send UNFOCUS event when there was a previously focused note', async () => {
        // GIVEN - first focus on a note
        const notePath = testNotePath;
        await handler.handleFocusChange(notePath);
        vi.clearAllMocks();

        // WHEN - switch to null (unfocus)
        await handler.handleFocusChange(null);

        // THEN
        expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledWith({
          notePath: testNotePath,
          action: VisitAction.UNFOCUS,
          timestampMillisSinceEpoch: expect.any(Number),
        });
      });

      it('should reset lastNotifiedNotePath to null', async () => {
        // GIVEN - first focus on a note
        const notePath = testNotePath;
        await handler.handleFocusChange(notePath);

        // WHEN - switch to null (unfocus)
        await handler.handleFocusChange(null);

        // THEN - verify by calling unfocus again, should not send another UNFOCUS
        vi.clearAllMocks();
        await handler.handleFocusChange(null);
        expect(mockThorgServerClient.enqueueVisitEventByNotePath).not.toHaveBeenCalled();
      });

      it('should not send UNFOCUS event when no note was previously focused', async () => {
        // WHEN - switch to null without previous focus
        await handler.handleFocusChange(null);

        // THEN
        expect(mockThorgServerClient.enqueueVisitEventByNotePath).not.toHaveBeenCalled();
      });

      it('should handle server errors gracefully during unfocus', async () => {
        // GIVEN - first focus on a note
        const notePath = testNotePath;
        await handler.handleFocusChange(notePath);

        // Configure server to fail on unfocus
        const serverError = new Error('Server connection failed');
        mockThorgServerClient.enqueueVisitEventByNotePath = vi.fn().mockRejectedValue(serverError);

        // WHEN - switch to null (unfocus)
        await handler.handleFocusChange(null);

        // THEN - wait a bit for the catch block to execute
        await new Promise((resolve) => setTimeout(resolve, 10));
        expect(mockOut.errorNoWaiting).toHaveBeenCalledWith(
          'Failed to record FOCUS event to server',
          expect.any(Object)
        );
      });
    });

    describe('focus switching scenarios', () => {
      it('should handle switching from one note to another', async () => {
        // GIVEN - focus on first note
        const firstNotePath = TestPaths.custom('path', 'to', 'first');
        await handler.handleFocusChange(firstNotePath);
        vi.clearAllMocks();

        // WHEN - switch to second note
        const secondNotePath = TestPaths.custom('path', 'to', 'second');
        await handler.handleFocusChange(secondNotePath);

        // THEN - should only send FOCUS for second note (no UNFOCUS for first)
        expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledTimes(1);
        expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledWith({
          notePath: secondNotePath,
          action: VisitAction.FOCUS,
          timestampMillisSinceEpoch: expect.any(Number),
        });
      });
    });
  });

  describe('dispose', () => {
    it('should implement dispose method', () => {
      expect(() => handler.dispose()).not.toThrow();
    });
  });
});
