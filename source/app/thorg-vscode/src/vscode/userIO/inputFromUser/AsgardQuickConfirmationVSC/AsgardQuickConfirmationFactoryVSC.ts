import {
  AsgardQuickConfirmationConfig,
  AsgardQuickConfirmationFactory,
  AsgardQuickPickFactory,
  ConfirmationResult,
} from '@thorg/core-shared';

/**
 * VSCode implementation of AsgardQuickConfirmationFactory.
 *
 * Delegates to AsgardQuickPickFactory internally to present Yes/No choices
 * to the user and returns a self-documenting ConfirmationResult.
 */
export class AsgardQuickConfirmationFactoryVSC implements AsgardQuickConfirmationFactory {
  constructor(private readonly quickPickFactory: AsgardQuickPickFactory) {}

  /**
   * Show a confirmation dialog and wait for user response.
   *
   * Creates an AsgardQuickPick internally with Yes/No choices,
   * then disposes it after the user makes a selection or dismisses.
   *
   * @param config - Configuration for the confirmation dialog
   * @returns CONFIRMED if user selected Yes, NOT_CONFIRMED if selected No or dismissed
   */
  async confirm(config: AsgardQuickConfirmationConfig): Promise<ConfirmationResult> {
    const picker = this.quickPickFactory.create<boolean>({
      title: config.title ?? 'Confirm',
      placeholder: config.question,
    });

    try {
      const result = await picker.show([
        { label: config.confirmLabel ?? 'Yes', data: true },
        { label: config.declineLabel ?? 'No', data: false },
      ]);

      return result?.data === true ? ConfirmationResult.CONFIRMED : ConfirmationResult.NOT_CONFIRMED;
    } finally {
      picker.dispose();
    }
  }
}
