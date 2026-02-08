import { DocNoteIds, DocNoteIdV2Util, UserMessage, Val, ValType, verifySimple } from '@thorg/core-shared';
import { AbsoluteFilePath, ThorgConfigFile } from '../file';
import { UserMessageBuilder } from './UserMessageBuilder';
import { WorkspaceFoundResult } from '../startup';
import {
  ValidationIssue
} from '../startup/initialSetup/InitialSetupFlowRunner/ThorgInitialSetupData/StartupSetupConfigNoDefaults/storeL2/impl/InitSetupPersistableFilteringValidator';

export class UserMessageFactory {
  constructor(readonly userMessageBuilder: UserMessageBuilder) {
  }

  inSubtreeSearchRequiresNoteOpen(): UserMessage {
    return this.userMessageBuilder.withDocNotes(
      "In subtree Search requires a note to be open in the editor. Please open a note to perform a in-subtree search. So we know under which note's subtree to search.",
      [DocNoteIds.SearchQuickInSubtree]
    );
  }

  failedToConnectToServer(error: any): UserMessage {
    return this.userMessageBuilder.withoutDocNotesWithError('Failed to connect to Thorg Server.', error);
  }

  initSetup_UserHasCancelled(): UserMessage {
    return this.userMessageBuilder.withDocNotes(
      'Initial setup cancelled by user. Thorg is not configured and cannot be used until setup is completed. Restart VSCode and try again.',
      [DocNoteIds.InitialStartupSetup]
    );
  }

  thorgActivated(workspaceFoundResult: WorkspaceFoundResult): UserMessage {
    return this.userMessageBuilder.withoutDocNotes(
      `${DocNoteIdV2Util.formatAsMarkdownLink(DocNoteIds.ThorgActivated)}. Workspace: ${workspaceFoundResult.workspaceDirectory.path.path}, Info on finding workspace: ${workspaceFoundResult.blurb}`
    );
  }

  initSetup_PreExistingDataHadValidationIssues(issues: ValidationIssue[]) {
    verifySimple(issues.length > 0, 'There must be at least one issue to report.');

    return this.userMessageBuilder.withDocNotes(
      `Pre-existing initial setup data had the following validation issues: [${issues.map((issue) => issue.message).join(', ')}]. Will attempt to ask for new values and persist.`,
      [DocNoteIds.InitialStartupSetup]
    );
  }

  initSetup_failedToAutoInstallJavaMakeSureInternetIsConnectedAndRestartOrEnterJava(error: any): UserMessage {
    return this.userMessageBuilder.withDocNotes(
      `Failed to auto-install java. (this could be due to poor internet connection). You can check that your internet is good and restart Thorg to repeat the setup, or enter the full path to Java executable yourself.`,
      [DocNoteIds.InitialStartupSetup]
    );
  }

  serverDependentCommandCalledWhileServerIsNotReady(param: { commandId: string }) {
    return this.userMessageBuilder.withoutDocNotes(
      `Attempted to use Thorg server dependent command with ID:[${param.commandId}] while server is NOT ready yet. Try again after Thorg server completed its initialization successfully.`
    );
  }
}
