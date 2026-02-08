import { Directory } from '../../Directory';
import { NotUnderSCMHomeDirectory } from '../NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectory';
import { CombinedLogsDirectory } from './CombinedLogsDirectory';

export class CombinedLogsDirectoryImpl extends Directory implements CombinedLogsDirectory {
  readonly __brand = CombinedLogsDirectory.BRAND;

  constructor(parentDir: NotUnderSCMHomeDirectory) {
    super(parentDir.resolve(CombinedLogsDirectory.NAME));
  }
}
