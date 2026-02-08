import { HomeThorgDirectoryGitIgnoreFileImpl } from '../../../gitIgnore/surface/HomeThorgDirectoryGitIgnoreFileImpl';
import { NotUnderSCMHomeDirectoryImpl } from '../NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectoryImpl';
import { Directory } from '../../Directory';
import { HomeThorgDirectory } from './HomeThorgDirectory';
import { NotUnderSCMHomeDirectory } from '../NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectory';
import { HomeDirectory } from '../HomeDirectory/HomeDirectory';

export class HomeThorgDirectoryImpl extends Directory implements HomeThorgDirectory {
  readonly __brand = HomeThorgDirectory.BRAND;

  constructor(homeDir: HomeDirectory) {
    super(homeDir.resolve('.thorg'));
  }

  get notUnderScmDirectory(): NotUnderSCMHomeDirectory {
    return new NotUnderSCMHomeDirectoryImpl(this);
  }

  get gitIgnoreFile(): HomeThorgDirectoryGitIgnoreFileImpl {
    return new HomeThorgDirectoryGitIgnoreFileImpl(this);
  }
}
