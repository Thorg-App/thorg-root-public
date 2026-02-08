import { JavaExecutablePath } from '../../../data/JavaExecutablePath';
import { JavaDownloaderFactory } from '../../JavaDownloader';
import { ThorgCoreConstants } from '../../../../ThorgCoreConstants';
import { HomeThorgDirectory } from '../../../../file';
import { AsgardProgressExecutor, AsgardQuickInputExecutor, StatusBar } from '@thorg/core-shared';
import { OutFactory } from '@thorg/core-shared';
import { JavaPathFromUserValidator } from './JavaPathFromUserValidator';
import { OnValidationPassShowInStatusBar } from '@thorg/core-shared';
import { UserNotifierL1 } from '../../../../userIO';
import { PlatformDetector } from '../../../../util/platform/PlatformDetector';

/** Initial flow of setting up java runtime. */
export class JavaSetupFlow {
  constructor(
    private readonly javaSetupFlowInstallation: JavaSetupFlowInstallation,
    private readonly javaSetupFlowGetFromUser: JavaSetupFlowGetFromUser,
    private readonly userNotifierL1: UserNotifierL1
  ) {}

  async getJavaExecutablePath(
    shouldDownloadJava: boolean,
    presetJavaExecutablePath?: string
  ): Promise<JavaExecutablePath | undefined> {
    if (shouldDownloadJava) {
      try {
        return await this.javaSetupFlowInstallation.performJavaInstallation();
      } catch (e: any) {
        // If we fail to auto install java we will give the user a chance to enter jave themselves.
        this.userNotifierL1.initSetup_failedToAutoInstallJavaMakeSureInternetIsConnectedAndRestartOrEnterJava(e);

        return await this.javaSetupFlowGetFromUser.getJavaPathFromUser(presetJavaExecutablePath);
      }
    } else {
      return await this.javaSetupFlowGetFromUser.getJavaPathFromUser(presetJavaExecutablePath);
    }
  }
}

export class JavaSetupFlowInstallation {
  constructor(
    private readonly asgardProgressExecutor: AsgardProgressExecutor,
    private readonly homeThorgDirectory: HomeThorgDirectory,
    private readonly outFactory: OutFactory
  ) {}

  async performJavaInstallation(): Promise<JavaExecutablePath> {
    let javaAutoInstallDirectory =
      await this.homeThorgDirectory.notUnderScmDirectory.javaAutoInstallDirectory.recreateDeletingPreExistingFiles();

    const downloaderAndOptions = JavaDownloaderFactory.createForCurrentPlatform({
      version: ThorgCoreConstants.JAVA_VERSION_TO_USE_WHEN_DOWNLOADING,
      downloadDirectory: javaAutoInstallDirectory,
      outFactory: this.outFactory,
    });

    return (
      await this.asgardProgressExecutor.execute(async (progressReporter) => {
        return await downloaderAndOptions.downloader.downloadJre(downloaderAndOptions.options, progressReporter);
      })
    ).javaExecutablePath;
  }
}

export class JavaSetupFlowGetFromUser {
  constructor(
    private readonly statusBar: StatusBar,
    private readonly javaPathFromUserValidator: JavaPathFromUserValidator,
    private readonly asgardQuickInputExecutor: AsgardQuickInputExecutor
  ) {}

  async getJavaPathFromUser(
    presetJavaExecutablePath: string | undefined
  ): Promise<JavaExecutablePath | undefined> {
    const result = await this.asgardQuickInputExecutor.execute({
      title: 'Enter Java JRE/JDK full Path',
      prompt: `Enter the FULL path to your Java executable (JRE or JDK). It must have version ${ThorgCoreConstants.MIN_JAVA_VERSION}+`,
      placeholder: PlatformDetector.isWindows()
        ? 'C:\\path\\to\\bin\\java.exe'
        : '/path/to/bin/java',
      defaultValue: presetJavaExecutablePath || undefined,
      validator: this.javaPathFromUserValidator,
      onValidationChange: new OnValidationPassShowInStatusBar('Java Executable Path', this.statusBar),
    });

    if (!result.cancelled) {
      return new JavaExecutablePath(result.value!);
    } else {
      return undefined;
    }
  }
}
