import { ErrorLogsGetter } from "@thorg/core";
import { ensure, queueMacrotask, ThorgActivationStartMillis, ValError } from "@thorg/core-shared";
import { DateRangeUTCUtil } from "@thorg/core";
import { ErrorReportFormatter, ErrorReportFormatterVSC, SystemInfo } from "./ErrorReportFormatter";
import {
  ErrorReportsDirectory
} from "@thorg/core";
import { AsgardFile } from "@thorg/core";
import { vscodeShowPreview } from "../preview";
import vscode from "vscode";
import { VersionProvider } from "../../../util";
import * as os from "os";

export interface ErrorReportPresenter {
  displayErrorsInPreviewSinceStart(): Promise<void>
}

export class ErrorReportPresenterVSC implements ErrorReportPresenter {
  constructor(
    private readonly errorLogsGetter: ErrorLogsGetter,
    private readonly thorgActivationStartMillis: ThorgActivationStartMillis,
    private readonly errorReportsDirectory: ErrorReportsDirectory,
    private readonly versionProvider: VersionProvider,
    private readonly errorReportFormatter: ErrorReportFormatter
  ) {
  }

  async displayErrorsInPreviewSinceStart(): Promise<void> {
    return vscode.window.withProgress(
      {
        location: vscode.ProgressLocation.Notification,
        title: 'Thorg: Gathering error data...',
        cancellable: false,
      },
      async (progress) => {
        progress.report({message: ''});

        return await this.gatherAndPresentErrorReport();
      }
    );
  }

  private async gatherAndPresentErrorReport() {
    const collected = await this.errorLogsGetter.collectInMemory(
      DateRangeUTCUtil.fromStartTillNow(this.thorgActivationStartMillis),
    );

    const systemInfo = await this.collectSystemInfo();
    const formatted = this.errorReportFormatter.formatAsMarkdown(collected, systemInfo);
    const file = new AsgardFile(this.errorReportsDirectory.resolve(`thorg_error_report_${Date.now()}.md`));

    await this.errorReportsDirectory.mkdirs()
    await file.writeText(formatted)

    await vscodeShowPreview(file.path)

    return Promise.resolve(undefined);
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

