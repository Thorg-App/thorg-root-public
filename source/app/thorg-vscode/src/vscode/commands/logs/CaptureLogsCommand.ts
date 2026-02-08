import * as vscode from 'vscode';
import { NamedCommand } from '../../startup';
import {
  CombinedLogsCollector,
  CombinedLogsDirectory,
  UserMessagesDirectory,
  AsgardFile,
  AbsoluteFilePath,
  DateRangeUTC,
  EpochMillis
} from '@thorg/core';
import {
  CaptureLogsReportFormatter,
  SystemInfo
} from '../../userIO/outputToUser/captureLogsReport';
import { AsgardQuickPickFactoryVSC } from '../../userIO/inputFromUser/AsgardQuickPickVSC';
import {
  AsgardQuickPickChoice,
  ValError,
  ThorgActivationStartMillis,
  formatDurationApproximately,
  dateToISOButLocal
} from '@thorg/core-shared';
import { VersionProvider } from '../../util';
import { vscodeShowPreview } from '../../userIO/outputToUser/preview';
import { Out, OutFactory, Val, ValType } from '@thorg/core-shared';
import * as os from 'os';

/**
 * Time range specification for log capture.
 *
 * - 'relative': Captures logs from X minutes ago (e.g., "last 5 minutes")
 * - 'exact': Captures logs from an exact start time (e.g., "since activation")
 */
type TimeRangeChoice =
  | { type: 'relative'; minutes: number }
  | { type: 'exact'; startTime: EpochMillis };

/**
 * [thorg.logs.capture.combined.recent - Command To capture Recent logs](thorg://notes/gqq49b4y8p6y1qhlc780877)
 *
 * Command to capture combined logs for a user-selected time range.
 *
 * ID: thorg.logs.capture.combined.recent
 *
 * Flow:
 * 1. Show time range picker (5min - 2hr)
 * 2. Collect all logs for selected range
 * 3. Generate detailed report
 * 4. Display report in markdown preview
 *
 * @AnchorPoint("anchor_point.wCk4USdUcy2tc4CxecTpxmHf.E")
 */
export class CaptureLogsCommand implements NamedCommand {
  private readonly out: Out;

  constructor(
    private readonly combinedLogsCollector: CombinedLogsCollector,
    private readonly combinedLogsDirectory: CombinedLogsDirectory,
    private readonly userMessagesDirectory: UserMessagesDirectory,
    private readonly captureLogsReportFormatter: CaptureLogsReportFormatter,
    private readonly asgardQuickPickFactory: AsgardQuickPickFactoryVSC,
    private readonly versionProvider: VersionProvider,
    private readonly outFactory: OutFactory,
    private readonly thorgActivationStartMillis: ThorgActivationStartMillis
  ) {
    this.out = this.outFactory.getOutForClass('CaptureLogsCommand');
  }

  get id(): string {
    return 'thorg.logs.capture.combined.recent';
  }

  async func(): Promise<void> {
    await this.execute();
  }

  private async execute(): Promise<void> {
    try {
      // Step 1: Show time range picker (no progress yet - user is selecting)
      const selectedChoice = await this.showTimeRangePicker();
      if (selectedChoice === null) {
        this.out.infoNoWaiting('user_cancelled_time_range_selection');
        return; // User cancelled
      }

      // Step 2: Start progress notification after user selection
      return vscode.window.withProgress(
        {
          location: vscode.ProgressLocation.Notification,
          title: 'Thorg: Capturing logs...',
          cancellable: false
        },
        async (progress) => {
          progress.report({ message: '' });

          // Step 3: Calculate date range
          const dateRange = this.calculateDateRange(selectedChoice);

          // Step 4: Collect logs to file
          const collectResult = await this.combinedLogsCollector.collect(
            dateRange,
            this.combinedLogsDirectory
          );

          // Step 5: Check if any logs were collected
          if (collectResult.successCount === 0) {
            const rangeDescription = selectedChoice.type === 'relative'
              ? `${selectedChoice.minutes} minutes`
              : 'since activation';
            this.out.infoNoWaiting(
              'no_logs_found_for_time_range',
              new Val(rangeDescription, ValType.USER_INFO_MESSAGE, 'time_range_description')
            );
            vscode.window.showInformationMessage(
              `No logs found for the selected time range (${rangeDescription}).`
            );
            return;
          }

          this.out.infoNoWaiting(
            'logs_collected_successfully',
            new Val(collectResult.outputFilePath.path, ValType.FILE_PATH, 'output_file'),
            new Val(collectResult.successCount, ValType.COUNT, 'success_count')
          );

          // Step 6: Gather system info
          const systemInfo = await this.collectSystemInfo();

          // Step 7: Format report
          const formattedReport = this.captureLogsReportFormatter.formatAsMarkdown(
            collectResult.outputFilePath,
            collectResult.successCount,
            systemInfo,
            dateRange
          );

          // Step 8: Write message file
          const messageFileName = `capture_report_${Date.now()}.md`;
          const messageFile = new AsgardFile(
            this.userMessagesDirectory.resolve(messageFileName)
          );

          await this.userMessagesDirectory.mkdirs();
          await messageFile.writeText(formattedReport);

          this.out.infoNoWaiting(
            'report_generated_successfully',
            new Val(messageFile.path.path, ValType.FILE_PATH, 'report_file')
          );

          // Step 9: Show preview
          await vscodeShowPreview(messageFile.path);
        }
      );

    } catch (error) {
      this.out.errorNoWaiting(
        'capture_logs_command_failed',
        new ValError(error)
      );
      vscode.window.showErrorMessage(
        `Failed to capture logs: ${error instanceof Error ? error.message : String(error)}`
      );
      throw error;
    }
  }

  private async showTimeRangePicker(): Promise<TimeRangeChoice | null> {
    // Calculate duration since activation for display
    const currentMillis = Date.now();
    const durationMillis = currentMillis - this.thorgActivationStartMillis;

    // Display: Use standard rounding for readability
    const formattedDuration = formatDurationApproximately(durationMillis);

    // Format activation timestamp for description
    const activationTimestamp = dateToISOButLocal(
      new Date(this.thorgActivationStartMillis)
    );

    const choices: Array<AsgardQuickPickChoice<TimeRangeChoice>> = [
      {
        label: formattedDuration,
        description: `Since activation (${activationTimestamp})`,
        data: {
          type: 'exact',
          startTime: EpochMillis.fromMillis(this.thorgActivationStartMillis)
        }
      },
      {
        label: '5 minutes',
        description: 'Last 5 minutes of logs',
        data: { type: 'relative', minutes: 5 }
      },
      {
        label: '10 minutes',
        description: 'Last 10 minutes of logs',
        data: { type: 'relative', minutes: 10 }
      },
      {
        label: '15 minutes',
        description: 'Last 15 minutes of logs',
        data: { type: 'relative', minutes: 15 }
      },
      {
        label: '30 minutes',
        description: 'Last 30 minutes of logs',
        data: { type: 'relative', minutes: 30 }
      },
      {
        label: '1 hour',
        description: 'Last 1 hour of logs',
        data: { type: 'relative', minutes: 60 }
      },
      {
        label: '2 hours',
        description: 'Last 2 hours of logs',
        data: { type: 'relative', minutes: 120 }
      }
    ];

    const quickPick = this.asgardQuickPickFactory.create<TimeRangeChoice>({
      title: 'Select Time Range for Log Capture',
      placeholder: 'Choose how far back to capture logs',
      ignoreFocusOut: true
    });

    try {
      const selected = await quickPick.show(choices);
      return selected ? selected.data : null;
    } finally {
      quickPick.dispose();
    }
  }

  private calculateDateRange(choice: TimeRangeChoice): DateRangeUTC {
    const endMillis = EpochMillis.now();

    if (choice.type === 'exact') {
      // Use exact start time for "Since activation" - no approximation
      return {
        startMillis: choice.startTime,
        endMillis
      };
    } else {
      // Use relative time for fixed duration options
      const startMillis = EpochMillis.fromMillis(
        endMillis.millis - choice.minutes * 60 * 1000
      );
      return {
        startMillis,
        endMillis
      };
    }
  }

  private async collectSystemInfo(): Promise<SystemInfo> {
    const thorgVersion = await this.versionProvider.getExtensionVersion();
    const vscodeVersion = vscode.version;
    const osVersion = `${os.platform()} ${os.release()} (${os.arch()})`;

    return {
      thorgVersion,
      vscodeVersion,
      osVersion
    };
  }
}
