import { promises as fs } from 'fs';
import * as os from 'os';
import * as path from 'path';

export class DevFile {
  private static readonly devFilePath = path.join(os.tmpdir(), 'dev-file-vsc.txt');
  private static readonly startStamp = Date.now();

  static async appendLine(msg: string, addMetadataLikeTimestamp: boolean = true) {
    try {
      let formattedMessage = msg + '\n';

      if (addMetadataLikeTimestamp) {
        formattedMessage = `[elapsed: ${Date.now() - DevFile.startStamp}] ${formattedMessage}`;
      }

      await fs.appendFile(DevFile.devFilePath, formattedMessage, 'utf-8');
    } catch (e: any) {
      console.log('Failed to write to dev file: ' + e.message);
    }
  }

  static clear() {
    return fs.writeFile(DevFile.devFilePath, '', 'utf-8');
  }
}
