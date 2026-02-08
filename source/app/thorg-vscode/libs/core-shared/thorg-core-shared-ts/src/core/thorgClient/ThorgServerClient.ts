import { MatchedNotePreview, Note, SearchResponse } from './data';
import { PingResponse } from './data';
import { SearchNotesRequest } from './data';
import { ByPathRequest } from './data';
import { RecordVisitEventByPathRequest } from './data';
import { NoteIdsResponse } from './data';
import { DirectoryMonitoringHealthResponse } from './data';
import { GetVaultChoicesForNewNoteApiRequest, VaultChoicesApiReply } from './data';
import { CreateNoteApiRequest, CreateNoteApiReply } from './data';
import { AwaitSettledApiRequest, AwaitSettledApiResponse } from './data';
import { ThorgLightClient } from './ThorgLightClient';
import { VaultThorgServerClient } from './VaultThorgServerClient';
import { DevThorgServerClient } from './DevThorgServerClient';
import { MarkdownEditorThorgServerClient } from './MarkdownEditorThorgServerClient';
import { WikiLinkResolverThorgServerClient } from './WikiLinkResolverThorgServerClient';
import { ThorgSSEClient } from './ThorgSSEClient';
import { ServerBaseUrl } from '../util';
import { LogEntry } from '../logging/data';

/** Use {@link ThorgClientFactory} to get instance of this client.
 *
 * @AnchorPoint("anchor_point.VK0SVssj4b02QbTOtToUaiNe.E")
 * */
export interface ThorgServerClient extends ThorgLightClient {
  readonly baseUrl: ServerBaseUrl;
  readonly port: number;

  /** Vault management operations. */
  readonly vaultClient: VaultThorgServerClient;

  /** Development/benchmark operations. */
  readonly devClient: DevThorgServerClient;

  /** Active markdown editor synchronization operations. */
  readonly activeMarkdownEditorClient: MarkdownEditorThorgServerClient;

  /** Wiki link resolution operations. */
  readonly wikiLinkResolverClient: WikiLinkResolverThorgServerClient;

  /** SSE (Server-Sent Events) client for real-time updates. */
  readonly sseClient: ThorgSSEClient;

  shutdownServer(): Promise<unknown>;

  getNoteByPath(request: ByPathRequest): Promise<Note>;

  searchNotes(searchNotesRequest: SearchNotesRequest): Promise<SearchResponse>;

  ping(): Promise<PingResponse>;

  findFirstAnchorPointOpenInIntellij(anchorPoint: string): Promise<String>;

  enqueueVisitEventByNotePath(request: RecordVisitEventByPathRequest): Promise<void>;

  getAllNoteIds(): Promise<NoteIdsResponse>;

  disallowBackgroundLogSyncing(): Promise<void>;

  /**
   * Write log entries to the server.
   * This is a low-level operation for the logging system to send client logs to the server.
   */
  writeLogs(logEntries: LogEntry[]): Promise<void>;

  /**
   * Check directory monitoring health.
   *
   * Verifies that file system watching infrastructure is functioning correctly.
   * This includes checking that file watchers can be created and that system
   * limits (like inotify on Linux) are sufficient by creating a test file and
   * seeing that we get an event.
   *
   * @returns Health check result with pass/fail status and user-facing message
   */
  checkDirectoryMonitoring(): Promise<DirectoryMonitoringHealthResponse>;

  /**
   * Get available vault choices for creating a new note with the given name.
   *
   * @param request - Request containing the note name
   * @returns Available vault choices for note creation
   */
  getVaultChoicesForNoteCreation(request: GetVaultChoicesForNewNoteApiRequest): Promise<VaultChoicesApiReply>;

  /**
   * Create a new note in the specified vault.
   *
   * [createNewNote operation](thorg://notes/w5s5oq0uqukn7knyhbmq5jz)
   *
   * @param request - Request containing the note name and vault path
   * @returns The created note
   */
  createNewNote(request: CreateNoteApiRequest): Promise<CreateNoteApiReply>;

  /**
   * Awaits until all outstanding events have been processed.
   *
   * Useful for ensuring consistency after operations that trigger
   * asynchronous events (e.g., vault registration, file modifications).
   *
   * @param request - Request containing the timeout in milliseconds
   * @returns Response indicating whether the kernel settled within the timeout
   */
  awaitSettled(request: AwaitSettledApiRequest): Promise<AwaitSettledApiResponse>;
}
