import { JavaAutoInstallDirectoryImpl } from '../JavaAutoInstallDirectory/JavaAutoInstallDirectoryImpl';
import { HomeThorgDirectory } from '../HomeThorgDirectory/HomeThorgDirectory';
import { Directory } from '../../Directory';
import { NotUnderSCMHomeDirectory } from './NotUnderSCMHomeDirectory';
import { JavaAutoInstallDirectory } from '../JavaAutoInstallDirectory/JavaAutoInstallDirectory';
import { HomeThorgLogsDirectoryImpl } from '../PreInitLogDirectory/HomeThorgLogsDirectoryImpl';
import { HomeThorgLogsDirectory } from '../PreInitLogDirectory/HomeThorgLogsDirectory';
import { GeneratedReportsDirectory } from '../GeneratedReportsDirectory/GeneratedReportsDirectory';
import { GeneratedReportsDirectoryImpl } from '../GeneratedReportsDirectory/GeneratedReportsDirectoryImpl';
import { CombinedLogsDirectory } from '../CombinedLogsDirectory/CombinedLogsDirectory';
import { CombinedLogsDirectoryImpl } from '../CombinedLogsDirectory/CombinedLogsDirectoryImpl';
import { UserMessagesDirectory } from '../UserMessagesDirectory/UserMessagesDirectory';
import { UserMessagesDirectoryImpl } from '../UserMessagesDirectory/UserMessagesDirectoryImpl';

export class NotUnderSCMHomeDirectoryImpl extends Directory implements NotUnderSCMHomeDirectory {
  readonly __brand = NotUnderSCMHomeDirectory.BRAND;

  get javaAutoInstallDirectory(): JavaAutoInstallDirectory {
    return new JavaAutoInstallDirectoryImpl(this);
  }

  get logs(): HomeThorgLogsDirectory {
    return new HomeThorgLogsDirectoryImpl(this);
  }

  get generatedReports(): GeneratedReportsDirectory {
    return new GeneratedReportsDirectoryImpl(this);
  }

  get combinedLogs(): CombinedLogsDirectory {
    return new CombinedLogsDirectoryImpl(this);
  }

  get userMessages(): UserMessagesDirectory {
    return new UserMessagesDirectoryImpl(this);
  }

  constructor(homeThorgDirectory: HomeThorgDirectory) {
    super(homeThorgDirectory.resolve(NotUnderSCMHomeDirectory.NAME));
  }
}
