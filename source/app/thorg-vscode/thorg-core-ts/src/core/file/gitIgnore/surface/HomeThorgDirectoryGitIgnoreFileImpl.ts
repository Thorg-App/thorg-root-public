import { GitIgnoreFile, GitIgnoreFileRequiredEntry } from '../base';
import { HomeThorgDirectory } from '../../directory/surface/HomeThorgDirectory/HomeThorgDirectory';
import { NotUnderSCMHomeDirectory } from '../../directory/surface/NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectory';
import { HomeThorgDirectoryGitIgnoreFile } from '../surfaceInterface/HomeThorgDirectoryGitIgnoreFile';

export class HomeThorgDirectoryGitIgnoreFileImpl extends GitIgnoreFile implements HomeThorgDirectoryGitIgnoreFile {
  constructor(homeThorgDir: HomeThorgDirectory) {
    super(homeThorgDir, HomeThorgDirectoryGitIgnoreFileImpl.requiredEntries());
  }

  private static requiredEntries(): GitIgnoreFileRequiredEntry[] {
    return [
      new GitIgnoreFileRequiredEntry(
        NotUnderSCMHomeDirectory.NAME,
        'Machine specific configuration that should not be shared between machines.'
      ),
    ];
  }
}
