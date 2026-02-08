import { Directory } from '../../Directory';
import { GeneratedReportsDirectory } from './GeneratedReportsDirectory';
import { ErrorReportsDirectory } from './ErrorReportsDirectory';

export class ErrorReportsDirectoryImpl extends Directory implements ErrorReportsDirectory {
  readonly __brand = ErrorReportsDirectory.BRAND;

  constructor(parentDir: GeneratedReportsDirectory) {
    super(parentDir.resolve(ErrorReportsDirectory.NAME));
  }
}
