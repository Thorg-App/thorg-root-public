import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import { ThorgServerClient } from '@thorg/core-shared';

/**
 * Integration tests for createNewNote.
 *
 * [createNewNote operation](thorg://notes/w5s5oq0uqukn7knyhbmq5jz)
 */
describe('ThorgServerClient.createNewNote.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerClient.createNewNote.integtest');
  let client: ThorgServerClient;
  let testVaultPath: string;

  beforeAll(async () => {
    out.infoNoWaiting('Starting createNewNote integration test...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();
    out.infoNoWaiting('Server client obtained successfully');

    // Get a valid vault path from getVaultChoicesForNoteCreation
    const vaultChoices = await client.getVaultChoicesForNoteCreation({ noteName: 'test-note' });
    expect(vaultChoices.choices.length).toBeGreaterThan(0);
    testVaultPath = vaultChoices.choices[0].path;
    out.infoNoWaiting('Using vault path for tests');
  }, 30_000);

  describe('GIVEN ThorgServerClient', () => {
    describe('WHEN createNewNote is called with valid parameters', () => {
      it('THEN should return a note with expected properties', async () => {
        const uniqueSuffix = Date.now();
        const request = {
          noteName: `integ-test-note-${uniqueSuffix}.md`,
          vaultPath: testVaultPath,
        };

        const response = await client.createNewNote(request);

        expect(response).toBeDefined();
        expect(response.note).toBeDefined();
        expect(response.note.id).toBeDefined();
        expect(typeof response.note.id).toBe('string');
      });

      it('THEN the created note should have the correct name', async () => {
        const uniqueSuffix = Date.now();
        const noteName = `integ-test-note-name-${uniqueSuffix}.md`;
        const request = {
          noteName: noteName,
          vaultPath: testVaultPath,
        };

        const response = await client.createNewNote(request);

        expect(response.note.name).toContain('integ-test-note-name');
      });

      it('THEN the created note should have the correct vault', async () => {
        const uniqueSuffix = Date.now();
        const request = {
          noteName: `integ-test-vault-check-${uniqueSuffix}.md`,
          vaultPath: testVaultPath,
        };

        const response = await client.createNewNote(request);

        expect(response.note.vault).toBeDefined();
        expect(typeof response.note.vault).toBe('string');
      });
    });
  });
});
