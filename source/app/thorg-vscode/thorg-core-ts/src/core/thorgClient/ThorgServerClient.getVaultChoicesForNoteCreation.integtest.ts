import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import { ThorgServerClient } from '@thorg/core-shared';

/**
 * Integration tests for getVaultChoicesForNoteCreation.
 */
describe('ThorgServerClient.getVaultChoicesForNoteCreation.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerClient.getVaultChoicesForNoteCreation.integtest');
  let client: ThorgServerClient;

  beforeAll(async () => {
    out.infoNoWaiting('Starting getVaultChoicesForNoteCreation integration test...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();
    out.infoNoWaiting('Server client obtained successfully');
  }, 30_000);

  describe('GIVEN ThorgServerClient', () => {
    describe('WHEN getVaultChoicesForNoteCreation is called', () => {
      it('THEN should return vault choices for a valid note name', async () => {
        const request = { noteName: 'test-note' };

        const response = await client.getVaultChoicesForNoteCreation(request);

        expect(response).toBeDefined();
        expect(response.choices).toBeDefined();
        expect(Array.isArray(response.choices)).toBe(true);
      });

      it('THEN each vault choice should have name and path', async () => {
        const request = { noteName: 'sample-note' };

        const response = await client.getVaultChoicesForNoteCreation(request);

        if (response.choices.length > 0) {
          const firstChoice = response.choices[0];
          expect(firstChoice.name).toBeDefined();
          expect(typeof firstChoice.name).toBe('string');
          expect(firstChoice.path).toBeDefined();
          expect(typeof firstChoice.path).toBe('string');
        }
      });

      it('THEN should handle empty note name', async () => {
        const request = { noteName: '' };

        const response = await client.getVaultChoicesForNoteCreation(request);

        expect(response).toBeDefined();
        expect(response.choices).toBeDefined();
        expect(Array.isArray(response.choices)).toBe(true);
      });
    });
  });
});
