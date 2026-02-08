import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import { ThorgServerClient } from '@thorg/core-shared';
import { SearchNotesRequest, SinceTimeFilter, GraphVisualizationRequest } from '@thorg/core-shared';
import { ValType, value } from '@thorg/core-shared';

var noteId: string | undefined = undefined;

/**
 * Basic sanity integration tests for ThorgServerClient.
 * These tests verify that the server client can perform basic operations
 * without throwing exceptions and returns reasonable results.
 */
describe.sequential('ThorgServerClient.shallowcheck.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerClient.shallowcheck.integtest');
  let client: ThorgServerClient;

  beforeAll(async () => {
    out.infoNoWaiting('Starting ThorgServerClient shallow check integration test...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();
    out.infoNoWaiting('Server client obtained successfully');
  }, 30_000); // Server startup should complete within 30 seconds

  describe('GIVEN ThorgServerClient', () => {
    it('WHEN searching with in subtree filter, then should not throw', async () => {
      const searchRequest: SearchNotesRequest = {
        searchString: 'a',
        inSubtreeNameFilter: 'b',
        noteNameTruncationMaxLength: 100,
      };

      const searchResults = await client.searchNotes(searchRequest);

      expect(searchResults).toBeDefined();
      expect(Array.isArray(searchResults.previews)).toBe(true);
      expect(typeof searchResults.noteCreationEligibility.isEligibleForNewNote).toBe('boolean');
    }, 10_000); // Search should be quick

    it('WHEN searching with letter "a" THEN should return results without throwing exceptions', async () => {
      const searchRequest: SearchNotesRequest = {
        searchString: 'a',
        noteNameTruncationMaxLength: 100,
      };

      const searchResponse = await client.searchNotes(searchRequest);

      expect(searchResponse).toBeDefined();
      expect(searchResponse.previews).toBeDefined();
      expect(Array.isArray(searchResponse.previews)).toBe(true);

      // Should return some results (letter 'a' is common)
      expect(searchResponse.previews.length).toBeGreaterThan(0);

      out.infoNoWaiting('Search completed successfully', value(searchResponse.previews.length, ValType.COUNT, 'result_count'));

      // Store the first note ID for later use
      noteId = searchResponse.previews[0].preview.id;
    }, 10_000); // Search should be quick

    it('WHEN pinging server THEN should return healthy status', async () => {
      const pingResult = await client.ping(); // Should return a result with status

      expect(pingResult).toBeDefined();
      expect(pingResult.status).toBe('healthy');

      out.infoNoWaiting('Ping completed successfully', value(pingResult, ValType.OBJ_USER_SPECIFIC, 'ping_result'));
    });

    it('WHEN searching with each predefined time filter THEN should return results without throwing exceptions', async () => {
      const predefinedFilters = Object.values(SinceTimeFilter);

      for (const filter of predefinedFilters) {
        const searchRequest: SearchNotesRequest = {
          searchString: 'a',
          noteNameTruncationMaxLength: 100,
          updateDateFilter: {
            predefined: filter,
          },
        };

        const searchResults = await client.searchNotes(searchRequest);

        expect(searchResults).toBeDefined();
        expect(Array.isArray(searchResults.previews)).toBe(true);
        expect(typeof searchResults.noteCreationEligibility.isEligibleForNewNote).toBe('boolean');
      }
    });

    it('WHEN requesting graph visualization data with saved noteId THEN should return results without throwing exceptions', async () => {
      // Skip test if we don't have a noteId from the search test
      if (!noteId) {
        throw new Error('noteId is not available. This test depends on the search test running first.');
      }

      const graphRequest: GraphVisualizationRequest = {
        origins: [
          {
            noteId: noteId,
            journeyDepths: {
              // Send empty journey depths to use defualt.
            },
          },
        ],
      };

      const graphResult = await client.getGraphVisualizationData(graphRequest);

      expect(graphResult).toBeDefined();
      expect(graphResult.nodes).toBeDefined();
      expect(Array.isArray(graphResult.nodes)).toBe(true);
      expect(Array.isArray(graphResult.edges)).toBe(true);

      out.infoNoWaiting(
        'Graph visualization request completed successfully',
        value(graphResult.nodes.length, ValType.COUNT, 'node_count'),
        value(graphResult.edges?.length ?? 0, ValType.COUNT, 'edge_count')
      );
    });
  });
});
