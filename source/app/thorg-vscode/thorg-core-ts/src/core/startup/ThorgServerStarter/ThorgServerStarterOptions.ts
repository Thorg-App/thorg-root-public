import { AbsoluteFilePath } from '../../file';
import { MaxHeapMemoryInMB } from '../../configuration/simpleTypes';
import { ThorgBackendConfig } from '../../config';

/**
 * Options for configuring and starting the Thorg Server JAR.
 */
export interface ThorgServerStarterOptions {
  readonly thorgBackendConfig: ThorgBackendConfig;

  /**
   * (Mandatory) The absolute file system path to the `thorg-server.jar` file.
   *
   * This path is typically determined by the VSCode extension using `context.extensionPath`.
   */
  readonly jarPath: AbsoluteFilePath;

  /**
   * (Optional) The command or absolute path to the Java executable.
   * If not provided, defaults to "java", assuming it's in the system PATH.
   * @example "/usr/lib/jvm/java-11-openjdk-amd64/bin/java"
   * @example "java"
   */
  readonly javaExecutablePath?: AbsoluteFilePath;

  /**
   * The maximum Java heap size in megabytes (MB).
   *
   * This will be translated to the JVM argument `-Xmx<value>m`.
   *
   * @example 512 (for -Xmx512m)
   */
  readonly maxHeapMemoryMB: MaxHeapMemoryInMB;

  /**
   * (Optional) The initial Java heap size in megabytes (MB).
   * If provided, this will be translated to the JVM argument `-Xms<value>m`.
   * @example 256 (for -Xms256m)
   */
  readonly initialHeapMemoryMB?: number;

  /**
   * (Optional) An array of additional JVM options to pass to the Java process.
   * Each string in the array should be a complete JVM option.
   * @example ['-Dthorg.custom.property=value', '-XX:+UseG1GC']
   */
  readonly additionalJavaOpts?: readonly string[];

  /**
   * (Optional) Callback function invoked when the server process exits.
   *
   * @param code - The exit code of the process. Null if the process exited due to a signal.
   * @param signal - The signal that caused the process to exit. Null if the process exited normally.
   */
  readonly onServerExit?: (code: number | null, signal: NodeJS.Signals | null) => void;

  /**
   * (Optional) Time in milliseconds to wait after sending SIGTERM before force-killing the process.
   * If not provided, defaults to 5000ms (5 seconds).
   * @example 10000 (for 10 seconds)
   */
  readonly forceKillAfterTimeoutMs?: number;
}
