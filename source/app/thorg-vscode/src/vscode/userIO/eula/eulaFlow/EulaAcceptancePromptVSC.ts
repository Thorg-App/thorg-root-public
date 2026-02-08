import * as vscode from 'vscode';
import { EulaAcceptancePrompt, EulaVersion } from '@thorg/core';
import { Out, OutFactory, Val, ValType } from '@thorg/core-shared';

/**
 * VSCode implementation of EULA acceptance prompt.
 *
 * This implementation uses VSCode's quick pick UI to prompt the user
 * to accept or reject the EULA.
 */
export class EulaAcceptancePromptVSC implements EulaAcceptancePrompt {
  private readonly out: Out;

  constructor(private readonly outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('EulaAcceptancePromptVSC');
  }

  async promptForAcceptance(eulaVersion: EulaVersion, previousVersion?: EulaVersion): Promise<boolean> {
    const versionString = EulaVersion.toString(eulaVersion);

    // Build contextual message
    const placeholder = previousVersion
      ? `A new EULA version ${versionString} requires your acceptance.`
      : `Thorg requires your acceptance of the EULA to continue.`;

    this.out.infoNoWaiting('Prompting user for EULA acceptance', new Val(eulaVersion, ValType.EULA_VERSION));

    const items: vscode.QuickPickItem[] = [
      {
        label: '$(x) Reject',
        description: 'I do not accept',
        detail: 'Thorg will not activate without EULA acceptance',
        picked: true, // Default selection
      },
      {
        label: '$(check) Accept',
        description: 'I have read and accept the End-User License Agreement',
        detail: `Accept EULA version ${versionString} and continue`,
      },
    ];

    const result = await vscode.window.showQuickPick(items, {
      placeHolder: placeholder,
      ignoreFocusOut: true, // Don't dismiss if user clicks outside
      title: 'Thorg - End-User License Agreement',
    });

    const accepted = result?.label.includes('Accept') ?? false;

    this.out.infoNoWaiting(
      'User EULA acceptance decision',
      new Val(accepted, ValType.USER_DECISION),
      new Val(eulaVersion, ValType.EULA_VERSION)
    );

    return accepted;
  }
}
