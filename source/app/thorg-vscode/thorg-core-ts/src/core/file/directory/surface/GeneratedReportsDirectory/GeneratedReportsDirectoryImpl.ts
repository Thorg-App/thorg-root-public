import { Directory } from '../../Directory';
import { NotUnderSCMHomeDirectory } from '../NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectory';
import { GeneratedReportsDirectory } from './GeneratedReportsDirectory';
import { ErrorReportsDirectory } from './ErrorReportsDirectory';
import { ErrorReportsDirectoryImpl } from './ErrorReportsDirectoryImpl';

export class GeneratedReportsDirectoryImpl extends Directory implements GeneratedReportsDirectory {
  readonly __brand = GeneratedReportsDirectory.BRAND;

  get errorReports(): ErrorReportsDirectory {
    return new ErrorReportsDirectoryImpl(this);
  }

  constructor(parentDir: NotUnderSCMHomeDirectory) {
    super(parentDir.resolve(GeneratedReportsDirectory.NAME));
  }
}
