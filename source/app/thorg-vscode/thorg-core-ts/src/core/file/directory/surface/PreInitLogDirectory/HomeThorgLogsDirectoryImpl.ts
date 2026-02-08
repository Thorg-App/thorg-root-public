import { Directory } from '../../Directory';
import { NotUnderSCMHomeDirectory } from '../NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectory';
import { HomeThorgLogsDirectory } from './HomeThorgLogsDirectory';

export class HomeThorgLogsDirectoryImpl extends Directory implements HomeThorgLogsDirectory {
  readonly __brand = HomeThorgLogsDirectory.BRAND;

  constructor(parentDir: NotUnderSCMHomeDirectory) {
    super(parentDir.resolve('logs'));
  }
}
