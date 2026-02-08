import { describe, it, expect, beforeEach } from 'vitest';
import { ThorgClientProviderImpl } from './ThorgClientProviderImpl';
import { ThorgServerClient } from '../../ThorgServerClient';
import { ServerBaseUrl } from '../../../util';

describe('ThorgClientProviderImpl', () => {
  let provider: ThorgClientProviderImpl;
  let mockClient: ThorgServerClient;

  beforeEach(() => {
    provider = new ThorgClientProviderImpl();
    const mockVaultClient = {
      registerVault: async () => ({ vaultPath: '/test/vault', vaultName: 'test-vault', rootMdCreated: true }),
      deregisterVault: async () => ({ vaultPath: '/test/vault', vaultName: 'test-vault' }),
      getVaultListForRegistration: async () => [],
      getVaultListForDeregistration: async () => [],
    };
    const mockDevClient = {
      benchmarkTurnaround: async () => 'test-response',
      triggerTestEvent: async () => ({ eventId: 'test-event-id', payload: 'test-payload' }),
    };
    const mockSseClient = {
      baseUrl: 'http://test-server:8080' as ServerBaseUrl,
      connectToStream: () => ({ close: () => {} }),
      connectToMainWebviewStream: () => ({ close: () => {} }),
      connectToExtHostStream: () => ({ close: () => {} }),
    };
    const mockMarkdownEditorClient = {
      sendChangeFromNative: async () => ({ status: 'PROCESSED', message: '' }) as any,
      sendChangeFromWebview: async () => ({ status: 'PROCESSED', message: '' }) as any,
      getWikiLinkAutoCompletions: async () => ({ items: [] }) as any,
    };
    const mockWikiLinkResolverClient = {
      getMetadata: async () => ({ items: [] }),
      getTransclusionContent: async () => ({ items: [] }),
    };
    mockClient = {
      baseUrl: 'http://test-server:8080' as ServerBaseUrl,
      port: 8080,
      vaultClient: mockVaultClient,
      devClient: mockDevClient,
      activeMarkdownEditorClient: mockMarkdownEditorClient,
      wikiLinkResolverClient: mockWikiLinkResolverClient,
      sseClient: mockSseClient,
      shutdownServer: async () => ({}),
      getNoteByPath: async () => ({ id: 'test', title: 'Test Note', content: 'Test content' }) as any,
      searchNotes: async () => ({
        previews: [],
        noteCreationEligibility: {
          isEligibleForNewNote: false,
          noteNameForCreation: '',
          reasonWhyNotEligible: null,
          reason: null,
          existingNotes: [],
        },
      }),
      ping: async () => ({ status: 'ok' }) as any,
      findFirstAnchorPointOpenInIntellij: async () => 'test',
      enqueueVisitEventByNotePath: async () => {},
      getAllNoteIds: async () => ({ noteIds: [] }) as any,
      getGraphVisualizationData: async () => ({ nodes: [], edges: [] }) as any,
      getNoteIdByPath: async () => ({ noteId: 'test-id' }) as any,
      getNoteIdByPathOrNull: async () => ({ noteId: 'test-id' }) as any,
      getNoteById: async () => ({ id: 'test', title: 'Test Note', content: 'Test content' }) as any,
      disallowBackgroundLogSyncing: async () => {},
      writeLogs: async () => {},
      checkDirectoryMonitoring: async () => ({ passed: true, message: '✅ Directory monitoring is working correctly' }),
      getVaultChoicesForNoteCreation: async () => ({ choices: [] }),
      createNewNote: async () => ({ note: { id: 'test', vault: 'test-vault', name: 'test.md', md: '', description: null, title: 'Test', anchorPoint: null } }) as any,
      awaitSettled: async () => ({ settled: true }),
    } as ThorgServerClient;
  });

  describe('getServerClient', () => {
    it('should return a promise that waits for client to be set', async () => {
      // GIVEN a provider with no client set yet
      const clientPromise = provider.getClient();

      // WHEN we set the client after a brief delay
      setTimeout(() => {
        provider.setServerClient(mockClient);
      }, 10);

      // THEN the promise should resolve with the client
      const resolvedClient = await clientPromise;
      expect(resolvedClient).toBe(mockClient);
    });

    it('should return the same promise for multiple calls before client is set', () => {
      // GIVEN a provider with no client set
      // WHEN we call getServerClient multiple times
      const promise1 = provider.getClient();
      const promise2 = provider.getClient();
      const promise3 = provider.getClient();

      // THEN all calls should return the same promise instance
      expect(promise1).toBe(promise2);
      expect(promise2).toBe(promise3);
    });

    it('should immediately resolve if client is already set', async () => {
      // GIVEN a provider with client already set
      provider.setServerClient(mockClient);

      // WHEN we call getServerClient
      const clientPromise = provider.getClient();

      // THEN it should resolve immediately with the client
      const resolvedClient = await clientPromise;
      expect(resolvedClient).toBe(mockClient);
    });
  });

  describe('setServerClient', () => {
    it('should set the client and resolve pending promises', async () => {
      // GIVEN a provider with pending getServerClient calls
      const clientPromise1 = provider.getClient();
      const clientPromise2 = provider.getClient();

      // WHEN we set the client
      provider.setServerClient(mockClient);

      // THEN both promises should resolve with the client
      const [resolvedClient1, resolvedClient2] = await Promise.all([clientPromise1, clientPromise2]);

      expect(resolvedClient1).toBe(mockClient);
      expect(resolvedClient2).toBe(mockClient);
    });

    it('should throw error when called multiple times', () => {
      // GIVEN a provider with client already set
      provider.setServerClient(mockClient);

      // WHEN we try to set the client again
      // THEN it should throw an error
      expect(() => {
        provider.setServerClient(mockClient);
      }).toThrow('Server client has already been set');
    });

    it('should throw error when called with different clients', () => {
      // GIVEN a provider with client already set
      provider.setServerClient(mockClient);

      const anotherMockClient = {
        ...mockClient,
        baseUrl: 'http://another-server:8080',
      } as ThorgServerClient;

      // WHEN we try to set a different client
      // THEN it should throw an error
      expect(() => {
        provider.setServerClient(anotherMockClient);
      }).toThrow('Server client has already been set');
    });
  });

  describe('integration scenarios', () => {
    it('should handle rapid set and get operations', async () => {
      // GIVEN concurrent operations
      const getPromise = provider.getClient();

      // WHEN we immediately set the client
      provider.setServerClient(mockClient);

      // THEN the get operation should resolve correctly
      const resolvedClient = await getPromise;
      expect(resolvedClient).toBe(mockClient);
    });

    it('should maintain state consistency across multiple get calls after set', async () => {
      // GIVEN a provider with client set
      provider.setServerClient(mockClient);

      // WHEN we call getServerClient multiple times
      const [client1, client2, client3] = await Promise.all([
        provider.getClient(),
        provider.getClient(),
        provider.getClient(),
      ]);

      // THEN all should return the same client instance
      expect(client1).toBe(mockClient);
      expect(client2).toBe(mockClient);
      expect(client3).toBe(mockClient);
      expect(client1).toBe(client2);
      expect(client2).toBe(client3);
    });
  });
});
