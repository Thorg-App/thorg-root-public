import { AbsoluteFilePath } from '../../file';
import { JavaExecutablePathSimple } from '@thorg/core-shared';

/**
 * [javaExecutablePath](thorg://notes/qpv82ki9dujubuqmr35xv49)
 *
 * Path to full Java executable.
 * */
export class JavaExecutablePath extends AbsoluteFilePath {
  constructor(pathString: string) {
    super(pathString);
  }

  toSimple(): JavaExecutablePathSimple {
    return this.path as JavaExecutablePathSimple;
  }

  static fromSimple(simple: JavaExecutablePathSimple) {
    return new JavaExecutablePath(simple);
  }
}
