import { ThorgServerStarterOptions } from './ThorgServerStarterOptions';
import { Out, OutFactory, Val, ValType } from '@thorg/core-shared';
import { ThorgServerStarterError } from './ThorgServerStarterError';

export class ThorgServerJavaOptionsFormatter {
  private out: Out;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('ThorgServerJavaOptionsFormatter');
  }

  /**
   * Builds the Java command arguments array based on the provided options.
   *
   * This method:
   * - Validates and applies heap memory settings (-Xms, -Xmx)
   * - Warns about invalid heap configurations
   * - Adds user-specified JVM options
   * - Configures the JAR file and workspace path
   *
   * @param options - The options containing heap settings and other Java arguments.
   * @returns An array of command line arguments for the Java process.
   *
   * @private
   */
  formatOptions(options: ThorgServerStarterOptions): string[] {
    const javaArgs: string[] = [];

    if (options.initialHeapMemoryMB) {
      if (options.initialHeapMemoryMB <= 0) {
        this.out.warnNoWaiting(
          'invalid_initial_heap_memory',
          new Val(options.initialHeapMemoryMB, ValType.MEMORY_MB, 'initialHeapMemoryMB')
        );
      } else {
        javaArgs.push(`-Xms${options.initialHeapMemoryMB}m`);
      }
    }

    if (options.maxHeapMemoryMB) {
      if (options.maxHeapMemoryMB <= 0) {
        this.out.warnNoWaiting(
          'invalid_max_heap_memory',
          new Val(options.maxHeapMemoryMB, ValType.MEMORY_MB, 'maxHeapMemoryMB')
        );
      } else {
        javaArgs.push(`-Xmx${options.maxHeapMemoryMB}m`);
      }
    }

    if (
      options.initialHeapMemoryMB &&
      options.initialHeapMemoryMB > 0 &&
      options.maxHeapMemoryMB &&
      options.maxHeapMemoryMB > 0 &&
      options.initialHeapMemoryMB > options.maxHeapMemoryMB
    ) {
      throw new ThorgServerStarterError({
        message: 'initial_heap_exceeds_max_heap',
        values: [
          new Val(options.initialHeapMemoryMB, ValType.MEMORY_MB, 'initialHeapMemoryMB'),
          new Val(options.maxHeapMemoryMB, ValType.MEMORY_MB, 'maxHeapMemoryMB'),
        ],
      });
    }

    if (options.additionalJavaOpts) {
      javaArgs.push(...options.additionalJavaOpts);
    }

    // After [-jar my-app.jar] everything is fed into your main(args) array.

    javaArgs.push('-cp', options.jarPath.path);
    javaArgs.push('com.thorg.server.ThorgServerMain');

    const configJson = JSON.stringify(options.thorgBackendConfig);
    javaArgs.push('--config-json', configJson);

    return javaArgs;
  }
}
