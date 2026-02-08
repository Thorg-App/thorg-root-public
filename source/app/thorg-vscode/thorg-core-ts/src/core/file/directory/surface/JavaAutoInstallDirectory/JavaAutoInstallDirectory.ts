import { IDirectory } from '../../Directory';

/**
 * This is the directory where auto installation of java will take place.
 *
 * Under this directory we will have the temporary archive file and ultimately
 * will have the JRE directory once the archive is extracted.
 *
 * Key characteristic: we should be able to delete all the files under this
 * directory.
 * */
export interface JavaAutoInstallDirectory extends IDirectory {
  readonly __brand: typeof JavaAutoInstallDirectory.BRAND;
}

export namespace JavaAutoInstallDirectory {
  export const BRAND = 'JavaAutoInstallDirectory' as const;
}
