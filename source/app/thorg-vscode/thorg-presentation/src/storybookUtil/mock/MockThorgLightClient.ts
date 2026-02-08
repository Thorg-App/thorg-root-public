// A minimal mock ThorgLightClient class for storybook
import {
  ByPathRequest,
  MatchedNotePreview,
  Note,
  PingResponse,
  SearchNotesRequest,
  SearchResponse,
  ThorgLightClient,
  GraphVisualizationRequest,
  GraphVisualizationApiReply,
  NoteIdResponse,
  NoteIdNullableResponse,
} from '@thorg/core-shared';
import { ThorgPresentationConstants } from '../../ThorgPresentationConstants';
import { StorybookConstants } from '../StorybookConstants';

export class MockThorgLightClient implements ThorgLightClient {
  private notesToReturn: MatchedNotePreview[];
  private simulateError: boolean;

  constructor(notes: MatchedNotePreview[], simulateError = false) {
    this.notesToReturn = notes;
    this.simulateError = simulateError;
    // ThorgServerClient constructor expects (baseUrl: string, outFactory: OutFactory)
    // We don't need these for the mock's searchNotes, but to satisfy the type,
    // we can pass dummy values or make the actual ThorgServerClient interface more flexible for mocking if needed.
    // For now, this class *implements* ThorgServerClient, so its methods must match.
    // The actual ThorgServerClient has a constructor (baseUrl: string, outFactory: OutFactory).
    // This mock doesn't need to call super() or use those if we only care about searchNotes.
  }

  getNoteByPath(request: ByPathRequest): Promise<Note> {
    throw new Error('Method not implemented.');
  }

  async getNoteIdByPath(notePath: string): Promise<NoteIdResponse> {
    await new Promise((resolve) =>
      setTimeout(resolve, StorybookConstants.SIMULATED_DELAY_ON_THORG_SERVER_API_CALL_MILLIS)
    ); // Simulate API delay

    if (this.simulateError) {
      throw new Error('Simulated API Error: Failed to fetch note ID.');
    }

    // Return a mock note ID based on the path
    return {
      id: `mock-note-id-${notePath.replace(/[^a-zA-Z0-9]/g, '-')}`,
    };
  }

  async getNoteIdByPathOrNull(notePath: string): Promise<NoteIdNullableResponse> {
    await new Promise((resolve) =>
      setTimeout(resolve, StorybookConstants.SIMULATED_DELAY_ON_THORG_SERVER_API_CALL_MILLIS)
    ); // Simulate API delay

    if (this.simulateError) {
      throw new Error('Simulated API Error: Failed to fetch note ID or null.');
    }

    // Simulate some paths not being found
    if (notePath.includes('nonexistent') || notePath.includes('missing')) {
      return {
        id: null,
        reason: `Note not found for path=[${notePath}]`,
      };
    }

    // Return a mock note ID based on the path
    return {
      id: `mock-note-id-${notePath.replace(/[^a-zA-Z0-9]/g, '-')}`,
      reason: '',
    };
  }

  async getNoteById(id: string): Promise<Note> {
    await new Promise((resolve) =>
      setTimeout(resolve, StorybookConstants.SIMULATED_DELAY_ON_THORG_SERVER_API_CALL_MILLIS)
    ); // Simulate API delay

    if (this.simulateError) {
      throw new Error('Simulated API Error: Failed to fetch note by ID.');
    }

    // Return a mock note based on the ID
    return {
      id: id,
      vault: 'default',
      name: `mock-note-${id}`,
      title: `Mock Note ${id}`,
      description: `This is a mock note with ID ${id}`,
      md: `# Mock Note ${id}\n\nThis is a mock note body for ID ${id}.`,
      anchorPoint: null,
    };
  }

  async shutdownServer(): Promise<unknown> {
    throw new Error('Method not implemented.');
  }

  ping(): Promise<PingResponse> {
    throw new Error('Method not implemented.');
  }

  public async searchNotes(searchNotesRequest: SearchNotesRequest): Promise<SearchResponse> {
    const query = searchNotesRequest.searchString;

    const maxResultCount: number =
      searchNotesRequest.maxResultCount ?? ThorgPresentationConstants.QUICK_SEARCH_DEFAULT_MAX_RESULTS;

    await new Promise((resolve) =>
      setTimeout(resolve, StorybookConstants.SIMULATED_DELAY_ON_THORG_SERVER_API_CALL_MILLIS)
    ); // Simulate API delay

    if (this.simulateError) {
      throw new Error('Simulated API Error: Failed to fetch notes.');
    }

    if (!query.trim()) {
      return {
        previews: [],
        noteCreationEligibility: {
          isEligibleForNewNote: false,
          noteNameForCreation: '',
          reasonWhyNotEligible: null,
          reason: null,
          existingNotes: [],
        },
      };
    }

    const results = this.notesToReturn
      .filter(
        (item) =>
          item.preview.title.toLowerCase().includes(query.toLowerCase()) ||
          item.preview.name.toLowerCase().includes(query.toLowerCase()) ||
          (item.preview.description && item.preview.description.toLowerCase().includes(query.toLowerCase()))
      )
      .slice(0, maxResultCount);

    return {
      previews: results,
      // Mock always allows creating new notes
      noteCreationEligibility: {
        isEligibleForNewNote: true,
        noteNameForCreation: query,
        reasonWhyNotEligible: null,
        reason: null,
        existingNotes: [],
      },
    };
  }

  public async getGraphVisualizationData(request: GraphVisualizationRequest): Promise<GraphVisualizationApiReply> {
    await new Promise((resolve) =>
      setTimeout(resolve, StorybookConstants.SIMULATED_DELAY_ON_THORG_SERVER_API_CALL_MILLIS)
    ); // Simulate API delay

    if (this.simulateError) {
      throw new Error('Simulated API Error: Failed to fetch graph visualization data.');
    }

    // Return a simple mock graph with empty nodes and edges
    return {
      nodes: [],
      edges: [],
    };
  }
}
