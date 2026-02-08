import * as fs from 'fs/promises';
import * as os from 'os';
import * as path from 'path';

export class LogFilePathHelper {
  // If you modify this method also adjust 'THORG_VS_CODE_LOG_FILE'
  // development environment variable.
  public static async logFilePathMakeIfNeeded(): Promise<string> {
    // TODO: [Support Windows Path Files](thorg://notes/zbh6q5q1ur5x7fwugeze5kj)

    // [Log Path (Dry Violation)](thorg://notes/fnwmrv0bhhlsc0duwy890bi)
    const logDir = path.join(os.tmpdir(), 'thorg');

    try {
      await fs.access(logDir);
    } catch {
      await fs.mkdir(logDir, { recursive: true });
    }

    // [Log Path (Dry Violation)](thorg://notes/fnwmrv0bhhlsc0duwy890bi)
    return path.join(logDir, 'thorg-vs-code-extension.log');
  }
}
