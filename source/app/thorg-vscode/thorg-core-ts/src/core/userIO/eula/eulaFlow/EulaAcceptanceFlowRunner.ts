import { EulaAcceptanceManager } from '../acceptanceManager/EulaAcceptanceManager';
import { EulaVersionProvider } from '../version/EulaVersionProvider';
import { EulaVersion } from '../version/EulaVersion';
import { EulaPresenter } from './EulaPresenter';
import { EulaAcceptancePrompt } from './EulaAcceptancePrompt';
import { EulaAcceptanceFlowResult } from './data/EulaAcceptanceFlowResult';
import { Out, OutFactory, UserNotifierL0, Val, ValType, ValError } from '@thorg/core-shared';

/**
 * Orchestrates the EULA acceptance flow.
 *
 * This class is responsible for:
 * 1. Checking if EULA acceptance is needed
 * 2. Presenting the EULA to the user if needed
 * 3. Prompting for acceptance
 * 4. Storing the acceptance state
 *
 * Similar pattern to InitialSetupFlowRunner.
 */
export class EulaAcceptanceFlowRunner {
  private readonly out: Out;

  constructor(
    private readonly eulaAcceptanceManager: EulaAcceptanceManager,
    private readonly eulaVersionProvider: EulaVersionProvider,
    private readonly eulaPresenter: EulaPresenter,
    private readonly eulaAcceptancePrompt: EulaAcceptancePrompt,
    private readonly userNotifierL0: UserNotifierL0,
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('EulaAcceptanceFlowRunner');
  }

  /**
   * Perform EULA acceptance flow if needed.
   *
   * This method checks if the user has already accepted the current EULA version.
   * If not, it presents the EULA and prompts for acceptance.
   *
   * @returns Result indicating whether EULA was accepted
   */
  async performEulaAcceptanceIfNeeded(): Promise<EulaAcceptanceFlowResult> {
    this.out.infoNoWaiting('Starting EULA acceptance flow check');

    try {
      // Get current EULA version
      const currentVersion = await this.eulaVersionProvider.getCurrentVersion();
      this.out.debugNoWaiting('Current EULA version', new Val(currentVersion, ValType.EULA_VERSION));

      // Get acceptance state
      const acceptanceState = await this.eulaAcceptanceManager.getState();

      // Check if user has already accepted current version
      if (
        acceptanceState.hasAccepted &&
        acceptanceState.acceptedVersion === EulaVersion.toString(currentVersion)
      ) {
        this.out.infoNoWaiting(
          'User has already accepted current EULA version',
          new Val(currentVersion, ValType.EULA_VERSION)
        );
        return EulaAcceptanceFlowResult.accepted();
      }

      // User needs to accept (either first time or new version)
      const previousVersion = acceptanceState.acceptedVersion
        ? EulaVersion.fromString(acceptanceState.acceptedVersion)
        : undefined;

      if (previousVersion) {
        this.out.infoNoWaiting(
          'EULA acceptance required - version update',
          new Val(currentVersion, ValType.EULA_VERSION),
          new Val(previousVersion, ValType.EULA_VERSION_PREVIOUS)
        );
      } else {
        this.out.infoNoWaiting('EULA acceptance required - first time', new Val(currentVersion, ValType.EULA_VERSION));
      }

      // Show EULA to user
      await this.eulaPresenter.showEula(currentVersion, previousVersion);

      // Prompt for acceptance
      const accepted = await this.eulaAcceptancePrompt.promptForAcceptance(currentVersion, previousVersion);

      if (accepted) {
        // Mark as accepted
        await this.eulaAcceptanceManager.markAsAccepted(EulaVersion.toString(currentVersion));
        this.out.infoNoWaiting('User accepted EULA', new Val(currentVersion, ValType.EULA_VERSION));
        return EulaAcceptanceFlowResult.accepted();
      } else {
        this.out.infoNoWaiting('User rejected EULA', new Val(currentVersion, ValType.EULA_VERSION));
        return EulaAcceptanceFlowResult.rejected();
      }
    } catch (error) {
      this.out.errorNoWaiting('EULA acceptance flow failed', new ValError(error));
      // Show user-friendly error message
      this.userNotifierL0.showErrorMessageRaw(
        'Failed to perform EULA acceptance check. Please restart VSCode and try again.'
      );
      // Treat errors as rejection for safety
      return EulaAcceptanceFlowResult.rejected();
    }
  }
}
