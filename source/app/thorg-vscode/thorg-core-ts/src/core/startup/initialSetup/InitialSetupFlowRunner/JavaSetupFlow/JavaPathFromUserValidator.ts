import { AsgardInputValidator, AsgardValidationResult } from '@thorg/core-shared';
import { AsgardFile, AbsoluteFilePath } from '../../../../file';
import { JavaVersionCheckerL0 } from '../../../JavaVersionCheck';

/** TODO: add this into our downloaded java as sanity test. */
export class JavaPathFromUserValidator implements AsgardInputValidator {
  constructor(private readonly javaVersionChecker: JavaVersionCheckerL0) {}

  async validate(value: string): Promise<AsgardValidationResult> {
    // Must be a valid path
    const filePath = new AbsoluteFilePath(value);

    function formatMessageWithValue(msg: string) {
      return msg;
      // I considered adding the path to every message, but I think it actually takes away
      // attention from the validation message itself
      //
      // Why path could make sense?: I thought the path might help if the validation
      // such as version checking takes too long to run.
    }

    if (await filePath.doesNotExistAsync()) {
      return {
        value,
        isValid: false,
        message: formatMessageWithValue('The specified path does NOT exist.'),
      };
    }

    if (await filePath.isDirectory()) {
      return {
        value,
        isValid: false,
        message: formatMessageWithValue(
          'The specified path is a directory, NOT a file. Please enter the full path to the java executable.'
        ),
      };
    }

    // BY now the path exists, and is NOT a directory. Hence, it must a be a file.

    const file = AsgardFile.fromPath(filePath);

    if (!(await file.isExecutableAsync())) {
      return {
        value,
        isValid: false,
        message: formatMessageWithValue('The specified file is NOT executable.'),
      };
    }

    try {
      const javaVersionCheckResult = await this.javaVersionChecker.check(file.path.path);

      if (!javaVersionCheckResult.isSupported) {
        return {
          value,
          isValid: false,
          message: formatMessageWithValue(
            `Java version ${javaVersionCheckResult.detectedVersion} detected, but version ${javaVersionCheckResult.requiredMajorVersion}+ is required.
(Detected major version: ${javaVersionCheckResult.majorVersion})`
          ),
        };
      }
    } catch (e: any) {
      return {
        value,
        isValid: false,
        message: formatMessageWithValue(
          `Failed to perform [${file.path.path} -version] check, error message: ` + e.message
        ),
      };
    }

    return {
      value,
      isValid: true,
      message: 'Valid java executable path that meets the minimum version requirement.',
    };
  }
}
