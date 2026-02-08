import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import { Note, ThorgServerClient } from '@thorg/core-shared';
import { SearchNoteRequestTestGenerator } from './SearchNoteRequestTestGenerator';

/**
 * Integration tests for ThorgServerClient.
 */
describe('ThorgServerClient.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerClient.integtest');
  let client: ThorgServerClient;

  beforeAll(async () => {
    out.infoNoWaiting('Starting ThorgServerClient integration test...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();
    out.infoNoWaiting('Server client obtained successfully');
  }, 30_000); // Server startup should complete within 30 seconds

  describe('GIVEN ThorgServerClient', () => {
    it('WHEN client is initialized THEN should be ready for testing', async () => {
      expect(client).toBeDefined();
      out.infoNoWaiting('Client is properly initialized');
    });

    it('WHEN ping THEN status is healthy', async () => {
      let response = await client.ping();

      expect(response.status).toBe('healthy');
    });

    describe('getNoteIdByPath', async () => {
      var note: Note | undefined = undefined;
      var noteId: string | undefined = undefined;

      beforeAll(async () => {
        const allNoteIds = (await client.getAllNoteIds()).ids;
        noteId = allNoteIds[0];
        note = await client.getNoteById(noteId);
      });

      it('sanity check - that we got a note for the id', () => {
        expect(noteId).toBeDefined();
        expect(note).toBeDefined();
        expect(note!!.id).toBe(noteId);
      });

      it('WHEN invalid note id THEN throw', async () => {
        await expect(client.getNoteById('invalid-id')).rejects.toThrowError();
      });
    });

    describe('getNoteIdByPathOrNull', () => {
      var note: Note | undefined = undefined;
      var noteId: string | undefined = undefined;

      beforeAll(async () => {
        const allNoteIds = (await client.getAllNoteIds()).ids;
        noteId = allNoteIds[0];
        note = await client.getNoteById(noteId);
      });

      it('WHEN valid path THEN return note id', async () => {
        expect(noteId).toBeDefined();
        expect(note).toBeDefined();

        // Construct the path from the note's vault and name
        const notePath = `${note!!.vault}/${note!!.name}.md`;

        const result = await client.getNoteIdByPathOrNull(notePath);

        expect(result.id).toBe(noteId);
        expect(result.reason).toBe(null);
      });

      it('WHEN invalid path THEN return null with reason', async () => {
        const invalidPath = 'nonexistent/invalid-path.md';

        const result = await client.getNoteIdByPathOrNull(invalidPath);

        expect(result.id).toBeNull();
        expect(result.reason).toContain('Note not found for path');
        expect(result.reason).toContain(invalidPath);
      });
    });

    describe('searchNotes - permutation sanity testing that the call does not throw', () => {
      let requests = SearchNoteRequestTestGenerator.generateTestRequests();

      it.each(requests)('test %s', async (request) => {
        let response = await client.searchNotes(request);

        expect(response).toBeDefined();
        expect(Array.isArray(response.previews)).toBe(true);
        expect(typeof response.noteCreationEligibility.isEligibleForNewNote).toBe('boolean');
      });
    });

    /**
     * Tests external use case behavior: user triggers quick search with empty or whitespace-only query.
     *
     * Documents a known server behavior where Micronaut Serde omits empty-string fields from JSON,
     * causing noteCreationEligibility.noteNameForCreation to be undefined on the TypeScript side.
     * The client-side fix (QuickPickFormatter) uses optional chaining to handle this safely.
     */
    describe('GIVEN empty or whitespace-only search queries', () => {
      const emptyAndWhitespaceQueries = ['', ' ', '  '];

      describe('WHEN searching with empty/whitespace query', () => {
        it.each(emptyAndWhitespaceQueries)(
          'THEN search completes without error for query=[%s]',
          async (query) => {
            const response = await client.searchNotes({
              searchString: query,
              noteNameTruncationMaxLength: 50,
            });

            expect(response).toBeDefined();
            expect(response.noteCreationEligibility).toBeDefined();
            expect(response.noteCreationEligibility.isEligibleForNewNote).toBe(false);
          }
        );

        it.each(emptyAndWhitespaceQueries)(
          'THEN noteNameForCreation is either a string or undefined for query=[%s]',
          async (query) => {
            const response = await client.searchNotes({
              searchString: query,
              noteNameTruncationMaxLength: 50,
            });

            // Server may omit empty-string fields (Micronaut Serde behavior).
            // Client-side code must handle noteNameForCreation being undefined.
            const nameForCreation = response.noteCreationEligibility.noteNameForCreation;
            expect(nameForCreation === undefined || typeof nameForCreation === 'string').toBe(true);
          }
        );
      });
    });
  });
});
