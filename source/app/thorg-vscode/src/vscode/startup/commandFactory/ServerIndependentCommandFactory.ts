import vscode from 'vscode';
import { OutFactory, ThorgActivationStartMillis } from '@thorg/core-shared';
import { StatusBar } from '@thorg/core-shared';
import { NamedCommand } from '../NamedCommand';
import { SelectMarkdownAllCommand } from '../../commands';
import { CloseAllUnmodifiedEditorsCommand } from '../../commands/noteEditor/multiple/git/CloseAllUnmodifiedEditorsCommand';
import { UserNotifierL1, CombinedLogsCollector, NotUnderSCMHomeDirectory } from '@thorg/core';
import { VSCodeGitUtil } from '../../util/git';
import { VersionProvider } from '../../util';
import { CaptureLogsCommand } from '../../commands/logs';
import { CaptureLogsReportFormatterVSC } from '../../userIO/outputToUser/captureLogsReport';
import { AsgardQuickPickFactoryVSC } from '../../userIO/inputFromUser/AsgardQuickPickVSC';
import { OpenWalkthroughCommand } from '../../commands/walkthrough';

/**
 * [ServerIndependentCommandFactory](thorg://notes/0f7g9n2vrbmoekxe6gtoczx)
 *
 * Factory for commands that do NOT require [thorgServer](thorg://notes/llcaatf4wkzm7c795znxis6).
 *
 * @AnchorPoint("anchor_point.NOOyu1mFgbvDwtU4LiVo6Qd9")
 * */
export class ServerIndependentCommandFactory {
  constructor(
    private readonly context: vscode.ExtensionContext,
    private readonly outFactory: OutFactory,
    private readonly statusBar: StatusBar,
    private readonly userNotifierL1: UserNotifierL1,
    private readonly vscodeGitUtil: VSCodeGitUtil,
    private readonly combinedLogsCollector: CombinedLogsCollector,
    private readonly notUnderSCMHomeDirectory: NotUnderSCMHomeDirectory,
    private readonly versionProvider: VersionProvider,
    private readonly thorgActivationStartMillis: ThorgActivationStartMillis
  ) {}

  getThorgServerIndependentCommands(): NamedCommand[] {
    return [
      this.getSingleNoteCommands(),
      this.getHelpCommands(),
    ].flat();
  }

  private getHelpCommands(): NamedCommand[] {
    return [
      new OpenWalkthroughCommand(),
    ];
  }

  private getSingleNoteCommands(): NamedCommand[] {
    return [
      new SelectMarkdownAllCommand(this.outFactory, this.statusBar),
      new CloseAllUnmodifiedEditorsCommand(this.vscodeGitUtil),
      new CaptureLogsCommand(
        this.combinedLogsCollector,
        this.notUnderSCMHomeDirectory.combinedLogs,
        this.notUnderSCMHomeDirectory.userMessages,
        new CaptureLogsReportFormatterVSC(this.outFactory),
        new AsgardQuickPickFactoryVSC(),
        this.versionProvider,
        this.outFactory,
        this.thorgActivationStartMillis
      ),
    ];
  }
}
