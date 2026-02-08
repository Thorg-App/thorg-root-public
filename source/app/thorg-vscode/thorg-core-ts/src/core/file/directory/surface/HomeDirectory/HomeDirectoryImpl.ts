import { Directory } from '../../Directory';
import os from 'os';
import { HomeThorgDirectoryImpl } from '../HomeThorgDirectory/HomeThorgDirectoryImpl';
import { HomeThorgDirectory } from '../HomeThorgDirectory/HomeThorgDirectory';
import { HomeDirectory } from './HomeDirectory';

export class HomeDirectoryImpl extends Directory implements HomeDirectory {
  readonly __brand = HomeDirectory.BRAND;

  /** private ctor to use factory method like the following instead:
   * - {@link realHomeDir}
   * */
  private constructor(path: string) {
    super(path);
  }

  get thorgHomeDirectory(): HomeThorgDirectory {
    return new HomeThorgDirectoryImpl(this);
  }

  public static async fakeHomeDirectory(fakeHomeDir: Directory) {
    await fakeHomeDir.verifyExistsAsync();

    return new HomeDirectoryImpl(fakeHomeDir.path.path);
  }

  public static realHomeDir(): HomeDirectoryImpl {
    const homePath = os.homedir();

    return new HomeDirectoryImpl(homePath);
  }
}
