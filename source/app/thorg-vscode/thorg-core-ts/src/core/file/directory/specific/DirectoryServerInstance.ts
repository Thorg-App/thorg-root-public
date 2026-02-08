import { AbsoluteFilePath } from '../../path';
import { Directory } from '../Directory';
import { SingleValueFileDescription, ThorgSystemSingleNumberFile } from '../../file/ThorgSystemSingleNumberFile';

/** [.thorg/tmp/server/instance](thorg://notes/tdwdqj2qj657ikmn7t4wooi) */
export class DirectoryServerInstance extends Directory {
  constructor(path: AbsoluteFilePath) {
    super(path);
  }

  /**
   * [Thorg server PID-file](thorg://notes/87n02txobiwhvm41pel8rlb)
   * */
  public get pidFile(): ThorgSystemSingleNumberFile {
    return new ThorgSystemSingleNumberFile(this.resolve('server.pid'), SingleValueFileDescription.SERVER_PID);
  }

  /** [server.port (Holds port number of Running Thorg Server)](thorg://notes/b707frllp0tl4z1k4s03h2z) */
  public get portFile(): ThorgSystemSingleNumberFile {
    return new ThorgSystemSingleNumberFile(this.resolve('server.port'), SingleValueFileDescription.SERVER_PORT);
  }
}
