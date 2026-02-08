import { IDirectory } from '../../Directory';
import { NotUnderSCMHomeDirectory } from '../NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectory';
import { HomeThorgDirectoryGitIgnoreFile } from '../../../gitIgnore/surfaceInterface/HomeThorgDirectoryGitIgnoreFile';

/**
 * [$HOME/.thorg](thorg://notes/j6rpr6f0qolqvr0mrzffufj)
 *
 * @AnchorPoint("anchor_point.PnUDA0H71LAXz6LKK7RKLtMA")
 * */
export interface HomeThorgDirectory extends IDirectory {
  readonly __brand: typeof HomeThorgDirectory.BRAND;
  readonly notUnderScmDirectory: NotUnderSCMHomeDirectory;

  readonly gitIgnoreFile: HomeThorgDirectoryGitIgnoreFile;
}

export namespace HomeThorgDirectory {
  export const BRAND = 'HomeThorgDirectory' as const;
}
