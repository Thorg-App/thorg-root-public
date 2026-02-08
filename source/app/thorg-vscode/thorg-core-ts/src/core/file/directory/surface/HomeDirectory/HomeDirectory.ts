import { IDirectory } from '../../Directory';
import { HomeThorgDirectory } from '../HomeThorgDirectory/HomeThorgDirectory';

/** Represents the $HOME directory. */
export interface HomeDirectory extends IDirectory {
  readonly __brand: typeof HomeDirectory.BRAND;
  readonly thorgHomeDirectory: HomeThorgDirectory;
}

export namespace HomeDirectory {
  export const BRAND = 'HomeDirectory' as const;
}
