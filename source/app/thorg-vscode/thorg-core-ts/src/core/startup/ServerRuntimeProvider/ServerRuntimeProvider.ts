import { MaxHeapMemoryInMB } from '../../configuration/simpleTypes';
import { JavaExecutablePath } from '../data/JavaExecutablePath';

/**
 * Runtime configuration data for Thorg server startup.
 */
export interface UserSetServerRuntimeInfo {
  /**
   * Path to the Java executable to use for running the server.
   */
  readonly javaExecutablePath: JavaExecutablePath;

  /**
   * Maximum heap memory in MB that should be allocated to the server.
   */
  readonly maxHeapMemoryMB: MaxHeapMemoryInMB;
}

/**
 * Provides runtime configuration and dependencies required for Thorg server startup.
 * This abstraction decouples the lifecycle manager from specific configuration sources.
 */
export interface ServerRuntimeProvider {
  /**
   * Gets all runtime configuration as a single object.
   */
  getRuntimeInfo(): Promise<UserSetServerRuntimeInfo>;
}
