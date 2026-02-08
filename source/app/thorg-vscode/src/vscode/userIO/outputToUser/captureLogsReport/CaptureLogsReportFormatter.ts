import { AbsoluteFilePath, DateRangeUTC, EpochMillis } from '@thorg/core';
import { Out, OutFactory, dateToISOButLocal, formatDurationApproximately } from '@thorg/core-shared';
import { Eta } from 'eta';

export interface SystemInfo {
  thorgVersion: string;
  vscodeVersion: string;
  osVersion: string;
}

export interface CaptureLogsReportFormatter {
  formatAsMarkdown(
    capturedLogsFile: AbsoluteFilePath,
    totalCount: number,
    systemInfo: SystemInfo,
    dateRange: DateRangeUTC
  ): string;
}

/**
 * Main template for capture logs report.
 *
 * Uses Eta templating syntax: <%= it.propertyName %>
 */
const CAPTURE_LOGS_REPORT_TEMPLATE = `
# Thorg Logs Captured Successfully

This report summarizes the captured logs for your requested time range.

## Captured Logs File

**Location**: \`<%= it.capturedLogsFile %>\`

This file contains ALL log levels that were logged during the selected time range.

## Time Range

- **Start**: <%= it.timeRange.startLocal %> (Local) / <%= it.timeRange.startUTC %> (UTC)

- **End**: <%= it.timeRange.endLocal %> (Local) / <%= it.timeRange.endUTC %> (UTC)

- **Duration**: <%= it.timeRange.duration %>

## Log Statistics

- **Total Log Entries**: <%= it.totalCount %>

## System Information

- **Thorg Version**: <%= it.systemInfo.thorgVersion %>

- **VSCode Version**: <%= it.systemInfo.vscodeVersion %>

- **OS**: <%= it.systemInfo.osVersion %>

## Next Steps

If you need to submit these logs for support or debugging:
1. Locate the captured logs file at the path shown above
2. Follow the submission instructions: [How to Submit Logs](https://notes.thorg.app/notes/2sn38ayspyg7wa9xgc58k0i/)

`;

export class CaptureLogsReportFormatterVSC implements CaptureLogsReportFormatter {
  private readonly eta: Eta;
  private readonly out: Out;

  constructor(private readonly outFactory: OutFactory) {
    this.out = this.outFactory.getOutForClass('CaptureLogsReportFormatterVSC');
    // Disable autoEscape since we're generating markdown, not HTML
    this.eta = new Eta({ autoEscape: false });
  }

  formatAsMarkdown(
    capturedLogsFile: AbsoluteFilePath,
    totalCount: number,
    systemInfo: SystemInfo,
    dateRange: DateRangeUTC
  ): string {
    const timeRange = this.formatTimeRange(dateRange);

    const templateData = {
      capturedLogsFile: capturedLogsFile.path,
      timeRange,
      totalCount,
      systemInfo
    };

    return this.eta.renderString(CAPTURE_LOGS_REPORT_TEMPLATE, templateData);
  }

  private formatTimeRange(dateRange: DateRangeUTC): {
    startLocal: string;
    startUTC: string;
    endLocal: string;
    endUTC: string;
    duration: string;
  } {
    const startDate = dateRange.startMillis.toDate();
    const endDate = dateRange.endMillis.toDate();

    const durationMs = dateRange.endMillis.millis - dateRange.startMillis.millis;

    return {
      startLocal: dateToISOButLocal(startDate),
      startUTC: startDate.toISOString(),
      endLocal: dateToISOButLocal(endDate),
      endUTC: endDate.toISOString(),
      duration: formatDurationApproximately(durationMs)
    };
  }
}
