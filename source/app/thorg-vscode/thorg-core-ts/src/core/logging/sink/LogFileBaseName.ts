import { Branded } from '@thorg/core-shared';

/**
 * Branded type for log file base names to ensure type safety.
 *
 * Example with Winston: 'app' as LogFileBaseName results in files like: app.2025_10_14.log
 * (Winston uses datePattern to format the filename)
 */
export type LogFileBaseName = Branded<string, 'LogFileBaseName'>;
