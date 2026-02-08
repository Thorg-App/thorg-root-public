import { MatchedNotePreview, Note, SearchResponse } from './data';
import { SearchNotesRequest } from './data/SearchNotesRequest';
import { GraphVisualizationRequest, GraphVisualizationApiReply } from './data/graph';
import { NoteIdResponse, NoteIdNullableResponse } from './data';

/**
 * Lightweight client interface for Thorg server communication.
 * Contains only the methods needed by the presentation layer.
 * This interface is implemented by ThorgServerClient in thorg-core-ts.
 */
export interface ThorgLightClient {
  /**
   * Search for notes based on the provided search request.
   * @param searchNotesRequest The search criteria including query string and options
   * @returns Promise resolving to search response with matched previews and eligibility for new note creation
   */
  searchNotes(searchNotesRequest: SearchNotesRequest): Promise<SearchResponse>;

  /**
   * Get graph visualization data for the specified origins.
   * @param request The graph visualization request with origins and journey depths
   * @returns Promise resolving to graph visualization data with nodes and edges
   */
  getGraphVisualizationData(request: GraphVisualizationRequest): Promise<GraphVisualizationApiReply>;

  /**
   * Get note ID by file path.
   * @param notePath The absolute path to the note file
   * @returns Promise resolving to the note ID
   */
  getNoteIdByPath(notePath: string): Promise<NoteIdResponse>;

  /**
   * Get note ID by file path, returning null ID in response if not found.
   *
   * @param notePath The absolute path to the note file
   * @returns Promise resolving to the note ID or response with null ID if not found
   */
  getNoteIdByPathOrNull(notePath: string): Promise<NoteIdNullableResponse>;

  /**
   * Get a note by its ID.
   * @param id The note ID to retrieve
   * @returns Promise resolving to the note data
   */
  getNoteById(id: string): Promise<Note>;
}
