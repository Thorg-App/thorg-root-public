import { IDirectory } from '../../Directory';
import { JavaAutoInstallDirectory } from '../JavaAutoInstallDirectory/JavaAutoInstallDirectory';
import { HomeThorgLogsDirectory } from '../PreInitLogDirectory/HomeThorgLogsDirectory';
import { GeneratedReportsDirectory } from '../GeneratedReportsDirectory/GeneratedReportsDirectory';
import { CombinedLogsDirectory } from '../CombinedLogsDirectory/CombinedLogsDirectory';
import { UserMessagesDirectory } from '../UserMessagesDirectory/UserMessagesDirectory';

/**
 * [$HOME/.thorg/not-under-scm](thorg://notes/slpbh6ww5zpe8d8554j3dhh)
 *
 * @AnchorPoint("anchor_point.69BrHMqpAHDu2VMHmkMyWode")*/
export interface NotUnderSCMHomeDirectory extends IDirectory {
  readonly __brand: typeof NotUnderSCMHomeDirectory.BRAND;
  readonly javaAutoInstallDirectory: JavaAutoInstallDirectory;
  readonly logs: HomeThorgLogsDirectory;
  readonly generatedReports: GeneratedReportsDirectory;
  readonly combinedLogs: CombinedLogsDirectory;
  readonly userMessages: UserMessagesDirectory;
}

export namespace NotUnderSCMHomeDirectory {
  export const NAME: string = 'not-under-scm';
  export const BRAND = 'NotUnderSCMHomeDirectory' as const;
}
