import axios, { AxiosInstance } from 'axios';
import { Out, OutFactory, Val, ValType, LogEntry } from '../../logging';
import { MatchedNotePreview, Note, SearchResponse } from '../data';
import { PingResponse } from '../data';
import { ThorgCoreSharedConstants } from '../../ThorgCoreSharedConstants';
import { SearchNotesRequest } from '../data';
import { ByPathRequest, ByIdRequest } from '../data';
import { NotesReply } from '../data';
import { GraphVisualizationRequest, GraphVisualizationApiReply } from '../data';
import { RecordVisitEventByPathRequest } from '../data';
import { NoteIdResponse, NoteIdNullableResponse, NoteIdsResponse } from '../data';
import { DirectoryMonitoringHealthResponse } from '../data';
import { GetVaultChoicesForNewNoteApiRequest, VaultChoicesApiReply } from '../data';
import { CreateNoteApiRequest, CreateNoteApiReply } from '../data';
import { AwaitSettledApiRequest, AwaitSettledApiResponse } from '../data';
import { ThorgBaseError } from '../../exception';
import { ThorgServerClient } from '../ThorgServerClient';
import { VaultThorgServerClient } from '../VaultThorgServerClient';
import { DevThorgServerClient } from '../DevThorgServerClient';
import { MarkdownEditorThorgServerClient } from '../MarkdownEditorThorgServerClient';
import { WikiLinkResolverThorgServerClient } from '../WikiLinkResolverThorgServerClient';
import { ThorgSSEClient } from '../ThorgSSEClient';
import { VaultThorgServerClientImpl } from './VaultThorgServerClientImpl';
import { DevThorgServerClientImpl } from './DevThorgServerClientImpl';
import { MarkdownEditorThorgServerClientImpl } from './MarkdownEditorThorgServerClientImpl';
import { WikiLinkResolverThorgServerClientImpl } from './WikiLinkResolverThorgServerClientImpl';
import { ThorgSSEClientImpl } from './ThorgSSEClientImpl';
import { ServerBaseUrl, ServerBaseUrlUtil } from '../../util';

/** Low-level HTTP client interface for Thorg server communication. */
export interface ThorgServerClientL0 {
  readonly baseUrl: ServerBaseUrl;
  readonly port: number;

  getCallWithRequest<T>(url: string): Promise<T>;

  postCallWithRequest<T>(url: string, request: any): Promise<T>;
}

/** Low-level HTTP client implementation using axios. */
export class ThorgServerClientL0Impl implements ThorgServerClientL0 {
  private client: AxiosInstance;
  private out: Out;
  public readonly baseUrl: ServerBaseUrl;

  constructor(baseUrl: ServerBaseUrl, outFactory: OutFactory) {
    this.baseUrl = baseUrl;
    this.out = outFactory.getOutForClass('ThorgServerClientL0');
    this.client = axios.create({
      baseURL: baseUrl,
      headers: { 'Content-Type': 'application/json' },
    });
  }

  get port(): number{
    return ServerBaseUrlUtil.getPort(this.baseUrl)
  }

  async getCallWithRequest<T>(url: string): Promise<T> {
    const startTime = performance.now();

    const response = await this.client.get<T>(url);

    const endTime = performance.now();
    const timeTakenMillis = endTime - startTime;

    this.out.infoNoWaiting(url, new Val(timeTakenMillis, ValType.MILLIS_ELAPSED, 'for_server_call'));

    if (response.status === 200) {
      return response.data;
    } else {
      throw new Error(`Failed calling GET to [${url}] with status=[${response.status}]`);
    }
  }

  async postCallWithRequest<T>(url: string, request: any): Promise<T> {
    const curlCommand = `curl -X POST -H "Content-Type: application/json" -d '${JSON.stringify(request)}' "${this.baseUrl}${url}"`;
    this.out.debugNoWaiting(url, new Val(curlCommand, ValType.CURL_COMMAND, 'curl_command'));

    const startTime = performance.now();

    const response = await this.client.post<T>(url, request);

    const endTime = performance.now();
    const timeTakenMillis = endTime - startTime;

    this.out.debugNoWaiting(
      url,
      new Val(request, ValType.OBJ_USER_SPECIFIC, 'request'),
      new Val(timeTakenMillis, ValType.MILLIS_ELAPSED, 'for_server_call')
    );

    if (response.status === 200) {
      return response.data;
    } else {
      throw new Error(`Failed calling POST to [${url}] with status=[${response.status}]`);
    }
  }
}

/** High-level Thorg server client implementation using L0 for HTTP operations. */
export class ThorgServerClientL1Impl implements ThorgServerClient {
  private l0Client: ThorgServerClientL0;
  private out: Out;
  public readonly vaultClient: VaultThorgServerClient;
  public readonly devClient: DevThorgServerClient;
  public readonly activeMarkdownEditorClient: MarkdownEditorThorgServerClient;
  public readonly wikiLinkResolverClient: WikiLinkResolverThorgServerClient;
  public readonly sseClient: ThorgSSEClient;

  constructor(l0Client: ThorgServerClientL0, outFactory: OutFactory) {
    this.l0Client = l0Client;
    this.out = outFactory.getOutForClass('ThorgServerClientL1');
    this.vaultClient = new VaultThorgServerClientImpl(l0Client);
    this.devClient = new DevThorgServerClientImpl(l0Client);
    this.activeMarkdownEditorClient = new MarkdownEditorThorgServerClientImpl(l0Client);
    this.wikiLinkResolverClient = new WikiLinkResolverThorgServerClientImpl(l0Client);
    this.sseClient = new ThorgSSEClientImpl(l0Client.baseUrl, outFactory);
  }
  get port(): number{
    return this.l0Client.port;
  }

  get baseUrl(): ServerBaseUrl {
    return this.l0Client.baseUrl;
  }

  findFirstAnchorPointOpenInIntellij(anchorPoint: string): Promise<String> {
    return this.l0Client.getCallWithRequest<String>(
      'dev/find-first-anchor-point-and-open-in/intellij?searchString=' + encodeURIComponent(anchorPoint)
    );
  }

  // TODO: add integ test.
  async getNoteByPath(request: ByPathRequest): Promise<Note> {
    const byPathRequest: ByPathRequest = request;

    const reply = await this.l0Client.postCallWithRequest<NotesReply>('notes/get/by-path', byPathRequest);

    if (reply.notes.length < 1) {
      throw new ThorgBaseError({
        message: `No note found for path`,
        values: [new Val(request.notePath, ValType.FILE_PATH, 'note_path')],
      });
    }

    if (reply.notes.length > 1) {
      throw new ThorgBaseError({
        message: `Multiple notes found for path, this should not happen as path could only have one note`,
        values: [new Val(request.notePath, ValType.FILE_PATH, 'note_path')],
      });
    }

    return reply.notes[0].note;
  }

  async getNoteById(id: string): Promise<Note> {
    const byIdRequest: ByIdRequest = { id };

    const reply = await this.l0Client.postCallWithRequest<NotesReply>('notes/get/by-id', byIdRequest);

    if (reply.notes.length < 1) {
      throw new ThorgBaseError({
        message: `No note found for id`,
        values: [new Val(id, ValType.NOTE_ID, 'note_id')],
      });
    }

    if (reply.notes.length > 1) {
      throw new ThorgBaseError({
        message: `Multiple notes found for id, this should not happen as id could only have one note`,
        values: [new Val(id, ValType.NOTE_ID, 'note_id')],
      });
    }

    return reply.notes[0].note;
  }

  async shutdownServer(): Promise<unknown> {
    return await this.l0Client.postCallWithRequest('admin/shutdown', {
      areYouSureOfShutdown: true,
    });
  }

  async searchNotes(searchNotesRequest: SearchNotesRequest): Promise<SearchResponse> {
    let request: any = {
      maxResultCount: ThorgCoreSharedConstants.QUICK_SEARCH_DEFAULT_MAX_RESULTS,
      ...searchNotesRequest,
    };

    return await this.simpleSearchForRequest(request);
  }

  async getGraphVisualizationData(request: GraphVisualizationRequest): Promise<GraphVisualizationApiReply> {
    return await this.l0Client.postCallWithRequest<GraphVisualizationApiReply>('graph/get-visualization', request);
  }

  async ping(): Promise<PingResponse> {
    try {
      const response = await this.l0Client.getCallWithRequest<PingResponse>('ping');

      // Validate that the response has the expected structure of a Thorg ping response.
      // If the response doesn't have required fields, it's likely from another service.
      if (!this.isValidPingResponse(response)) {
        throw new ThorgBaseError({
          message: 'invalid_ping_response_not_thorg_server',
          values: [new Val(response, ValType.OBJ_USER_SPECIFIC, 'response')],
        });
      }

      return {
        ...response,
        isReachable: true,
      };
    } catch (error) {
      // Check if this is a connection-level error (server not running)
      // These should return isReachable: false instead of throwing
      if (this.isConnectionError(error)) {
        return {
          status: 'UNREACHABLE',
          workspacePath: '',
          achievedStates: [],
          isReadyForVSC: false,
          isReachable: false,
          serverVersion: 'unknown',
          pid: -1,
        };
      }
      // For all other errors (invalid response, HTTP errors from other services),
      // rethrow to indicate a port conflict or other issue
      throw error;
    }
  }

  /**
   * Checks if an error is a connection-level error (server not running).
   * Connection errors should result in isReachable: false, not an exception.
   */
  private isConnectionError(error: unknown): boolean {
    if (error instanceof Error) {
      const message = error.message.toLowerCase();
      const axiosError = error as { code?: string; cause?: { code?: string } };

      // Check for connection refused
      if (
        message.includes('econnrefused') ||
        message.includes('connection refused') ||
        axiosError.code === 'ECONNREFUSED' ||
        axiosError.cause?.code === 'ECONNREFUSED'
      ) {
        return true;
      }

      // Check for connection timeout
      if (
        message.includes('etimedout') ||
        message.includes('timeout') ||
        axiosError.code === 'ETIMEDOUT' ||
        axiosError.code === 'ECONNABORTED'
      ) {
        return true;
      }

      // Check for network unreachable
      if (message.includes('enetunreach') || axiosError.code === 'ENETUNREACH') {
        return true;
      }
    }
    return false;
  }

  /**
   * Validates that a response has the required fields of a valid Thorg ping response.
   * This helps detect when another HTTP service is running on the expected Thorg port.
   */
  private isValidPingResponse(response: unknown): response is PingResponse {
    if (!response || typeof response !== 'object') {
      return false;
    }

    const r = response as Record<string, unknown>;

    // A valid Thorg ping response must have these fields
    // 'status' is required and should be a string
    // 'achievedStates' is required and should be an array
    return typeof r.status === 'string' && Array.isArray(r.achievedStates);
  }

  async enqueueVisitEventByNotePath(request: RecordVisitEventByPathRequest): Promise<void> {
    await this.l0Client.postCallWithRequest<void>('visit-history/enqueue-event/by-note-path', request);

    this.out.debugNoWaiting(
      'enqueued_visit_event',
      new Val(request.notePath, ValType.FILE_PATH, 'note_path'),
      new Val(request.action, ValType.OBJ_USER_SPECIFIC, 'action')
    );
  }

  async getNoteIdByPath(notePath: string): Promise<NoteIdResponse> {
    return await this.l0Client.getCallWithRequest<NoteIdResponse>(
      'notes/id/by-path?notePath=' + encodeURIComponent(notePath)
    );
  }

  async getNoteIdByPathOrNull(notePath: string): Promise<NoteIdNullableResponse> {
    return await this.l0Client.getCallWithRequest<NoteIdNullableResponse>(
      'notes/id/by-path-or-null?notePath=' + encodeURIComponent(notePath)
    );
  }

  async getAllNoteIds(): Promise<NoteIdsResponse> {
    return await this.l0Client.getCallWithRequest<NoteIdsResponse>('notes/id/all');
  }

  async disallowBackgroundLogSyncing(): Promise<void> {
    await this.l0Client.postCallWithRequest<void>('log/admin/disallow-background-syncing', {});
  }

  async writeLogs(logEntries: LogEntry[]): Promise<void> {
    const request = { logEntries };
    await this.l0Client.postCallWithRequest<void>('log/write', request);
  }

  async checkDirectoryMonitoring(): Promise<DirectoryMonitoringHealthResponse> {
    return await this.l0Client.getCallWithRequest<DirectoryMonitoringHealthResponse>(
      'health/deep/directory-monitoring'
    );
  }

  async getVaultChoicesForNoteCreation(request: GetVaultChoicesForNewNoteApiRequest): Promise<VaultChoicesApiReply> {
    return await this.l0Client.postCallWithRequest<VaultChoicesApiReply>(
      'note-creation/get-vault-choices',
      request
    );
  }

  async createNewNote(request: CreateNoteApiRequest): Promise<CreateNoteApiReply> {
    return await this.l0Client.postCallWithRequest<CreateNoteApiReply>(
      'note-creation/create-note',
      request
    );
  }

  async awaitSettled(request: AwaitSettledApiRequest): Promise<AwaitSettledApiResponse> {
    return await this.l0Client.postCallWithRequest<AwaitSettledApiResponse>(
      'sync/await-settled',
      request
    );
  }

  private async simpleSearchForRequest(request: { searchString: string; maxResultCount: number }): Promise<SearchResponse> {
    return await this.l0Client.postCallWithRequest<SearchResponse>(`note-previews/get/by-search`, request);
  }
}
