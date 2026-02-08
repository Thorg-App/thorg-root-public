import { ThorgServerClient } from '../../thorgClient';
import { ServerStatus } from './impl/states';

/**
 * [ThorgServerLifecycleManager](thorg://notes/kmixws8msb6872tuqlbmgoc)
 *
 * Manages the lifecycle of the Thorg Server process and client connections.
 *
 * Responsibilities:
 * - Starting new server instances when needed
 * - Connecting to existing server instances
 * - Managing server process lifecycle
 * - Providing ready server clients to consumers
 *
 * @AnchorPoint("anchor_point.ykOYtoX9y787jnNVyCtLJlKc")
 */
export interface ThorgServerLifecycleManager {
  ensureServerReady(): Promise<ThorgServerClient>;

  /**
   * Shuts down the server process and cleans up all resources.
   * Attempts graceful HTTP shutdown first, then handles process termination if we started it.
   *
   * Note: On Mac OS the server shuts down even without explicit call (parent process
   * terminates children). This behavior may not be consistent across OSes, so explicit
   * shutdown is recommended.
   */
  shutdownServer(): Promise<void>;

  getClient(): ThorgServerClient | null;

  getClientOrThrow(): ThorgServerClient;

  isServerReady(): boolean;

  getServerStatus(): ServerStatus;
}
