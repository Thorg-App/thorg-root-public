import {
  AsgardQuickInputExecutor,
  AsgardQuickInputOptions,
  AsgardQuickInputResult,
  OutFactory,
  ValError,
} from '@thorg/core-shared';
import vscode from 'vscode';

/**
 * VSCode implementation of AsgardQuickInputExecutor
 *
 * This wraps VSCode's showInputBox API to provide a VSCode-agnostic interface.
 */
export class VSCodeQuickInputExecutor implements AsgardQuickInputExecutor {
  constructor(private readonly outFactory: OutFactory) {}

  /**
   * Execute quick input operation with VSCode input box
   */
  async execute(options: AsgardQuickInputOptions): Promise<AsgardQuickInputResult> {
    const {
      title,
      prompt,
      defaultValue,
      placeholder,
      password = false,
      cancellable = true,
      validator,
      onValidationChange,
    } = options;

    try {
      const inputOptions: vscode.InputBoxOptions = {
        title,
        prompt,
        value: defaultValue,
        placeHolder: placeholder,
        password,
        ignoreFocusOut: true,
      };

      // Add validation function if provided
      if (validator) {
        inputOptions.validateInput = async (value: string): Promise<string | undefined> => {
          const result = await validator.validate(value);

          if (onValidationChange) {
            if (result.isValid) {
              await onValidationChange.onValid(result);
            } else {
              await onValidationChange.onInvalid(result);
            }
          }

          return result.isValid ? undefined : result.message;
        };
      }

      const result = await vscode.window.showInputBox(inputOptions);

      if (result === undefined) {
        return { cancelled: true };
      }

      return {
        value: result,
        cancelled: false,
      };
    } catch (error) {
      // Log error but return cancelled result
      const out = this.outFactory.getOutForClass('VSCodeQuickInputExecutor');
      // Best effort error logging, not awaiting
      // noinspection JSIgnoredPromiseFromCall
      out.errorNoWaiting('Quick input failed:', new ValError(error));

      return { cancelled: true };
    }
  }
}
