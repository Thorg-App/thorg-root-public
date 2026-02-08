import { PlatformDetector } from '../../util';

/** Utility class to help deal with string paths, this is primarily used when we are dealing
 *  with VSCode APIs.
 */
export class StringPathUtil {
  static normalizePath(path: string): string {
    return PlatformDetector.isWindows() ? path.toLowerCase() : path;
  }
}
