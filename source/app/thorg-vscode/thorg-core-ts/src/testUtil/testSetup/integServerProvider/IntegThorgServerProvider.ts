import { ThorgServerClient } from '../../../core/thorgClient';

/**
 * Provides a shared Thorg server instance for integration tests.
 *
 * The server is started lazily on first request and kept running throughout
 * the test execution. No explicit shutdown is performed - the server will
 * be automatically cleaned up when the parent test process terminates.
 */
export interface IntegThorgServerProvider {
  /**
   * Gets a ready-to-use ThorgServerClient for integration tests.
   *
   * On first call, this will:
   * - Create a test workspace with notes
   * - Start the Thorg server on a random port
   * - Return a client connected to that server
   *
   * Subsequent calls return the same client instance.
   *
   * @returns Promise that resolves to a ThorgServerClient
   */
  getServerClient(): Promise<ThorgServerClient>;
}
