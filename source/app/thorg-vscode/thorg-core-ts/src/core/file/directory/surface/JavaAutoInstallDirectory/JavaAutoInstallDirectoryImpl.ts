import { NotUnderSCMHomeDirectory } from '../NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectory';
import { Directory } from '../../Directory';
import { JavaAutoInstallDirectory } from './JavaAutoInstallDirectory';

export class JavaAutoInstallDirectoryImpl extends Directory implements JavaAutoInstallDirectory {
  readonly __brand = JavaAutoInstallDirectory.BRAND;

  constructor(parentDir: NotUnderSCMHomeDirectory) {
    super(parentDir.resolve('auto-installed-java'));
  }
}
