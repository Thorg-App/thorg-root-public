import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import {
  ThorgServerClient,
  RecordVisitEventByPathRequest,
  VisitAction,
  Note,
} from '@thorg/core-shared';

/**
 * Integration test for enqueueVisitEventByNotePath (fire-and-forget operation).
 *
 * Tests that client can successfully enqueue visit events to the server.
 */
describe('ThorgServerClient.enqueueVisitEventByNotePath.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerClientRecordVisit.integtest');
  let client: ThorgServerClient;
  let validNotePath: string;

  beforeAll(async () => {
    out.infoNoWaiting('Starting enqueueVisitEventByNotePath integration test...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();

    // Get a valid note path from the server for testing
    const allNoteIds = (await client.getAllNoteIds()).ids;
    expect(allNoteIds.length).toBeGreaterThan(0);

    const firstNoteId = allNoteIds[0];
    const note: Note = await client.getNoteById(firstNoteId);
    validNotePath = `${note.vault}/${note.name}.md`;

    out.infoNoWaiting('Integration test setup complete');
  }, 30_000);

  describe('GIVEN valid note path', () => {
    it('WHEN enqueuing FOCUS visit THEN completes without error', async () => {
      // GIVEN
      const request: RecordVisitEventByPathRequest = {
        notePath: validNotePath,
        action: VisitAction.FOCUS,
        timestampMillisSinceEpoch: Date.now(),
      };

      // WHEN / THEN - Should complete without throwing
      await expect(client.enqueueVisitEventByNotePath(request)).resolves.toBeUndefined();
    });

    it('WHEN enqueuing UNFOCUS visit THEN completes without error', async () => {
      // GIVEN
      const request: RecordVisitEventByPathRequest = {
        notePath: validNotePath,
        action: VisitAction.UNFOCUS,
        timestampMillisSinceEpoch: Date.now(),
      };

      // WHEN / THEN - Should complete without throwing
      await expect(client.enqueueVisitEventByNotePath(request)).resolves.toBeUndefined();
    });

    it('WHEN enqueuing multiple times THEN completes without error', async () => {
      // GIVEN - First call
      const firstRequest: RecordVisitEventByPathRequest = {
        notePath: validNotePath,
        action: VisitAction.FOCUS,
        timestampMillisSinceEpoch: Date.now(),
      };
      await client.enqueueVisitEventByNotePath(firstRequest);

      // WHEN - Second call with new timestamp
      const secondRequest: RecordVisitEventByPathRequest = {
        notePath: validNotePath,
        action: VisitAction.FOCUS,
        timestampMillisSinceEpoch: Date.now() + 1000,
      };

      // THEN - Should complete without throwing
      await expect(client.enqueueVisitEventByNotePath(secondRequest)).resolves.toBeUndefined();
    });
  });

  describe('GIVEN invalid file paths (fire-and-forget behavior)', () => {
    it('WHEN non-existent path THEN completes without error', async () => {
      // GIVEN
      const request: RecordVisitEventByPathRequest = {
        notePath: '/nonexistent/path/to/note.md',
        action: VisitAction.FOCUS,
        timestampMillisSinceEpoch: Date.now(),
      };

      // WHEN / THEN - Fire-and-forget: should complete without throwing
      // Server will log the skip reason internally
      await expect(client.enqueueVisitEventByNotePath(request)).resolves.toBeUndefined();
    });

    it('WHEN non-markdown file path THEN completes without error', async () => {
      // GIVEN
      const request: RecordVisitEventByPathRequest = {
        notePath: validNotePath.replace('.md', '.txt'), // Change extension
        action: VisitAction.FOCUS,
        timestampMillisSinceEpoch: Date.now(),
      };

      // WHEN / THEN - Fire-and-forget: should complete without throwing
      // Server will log the skip reason internally
      await expect(client.enqueueVisitEventByNotePath(request)).resolves.toBeUndefined();
    });
  });
});
