import vscode from 'vscode';
import { InputBoxParameters, QuickPickParameters } from './MultiInputStepDefinition';

/**
 * Multi-step input helper class
 */
export class MultiStepInput {
  static async run<T>(start: InputStep<T>): Promise<T | undefined> {
    const input = new MultiStepInput();
    return input.stepThrough(start);
  }

  private current?: vscode.QuickInput;
  private steps: InputStep<any>[] = [];

  private async stepThrough<T>(start: InputStep<T>): Promise<T | undefined> {
    let step: InputStep<any> | void = start;
    while (step) {
      this.steps.push(step);
      if (this.current) {
        this.current.enabled = false;
        this.current.busy = true;
      }
      try {
        step = await step(this);
      } catch (err) {
        if (err === InputFlowAction.back) {
          this.steps.pop();
          step = this.steps.pop();
        } else if (err === InputFlowAction.cancel) {
          step = undefined;
        } else {
          throw err;
        }
      }
    }
    if (this.current) {
      this.current.dispose();
    }
    return undefined;
  }

  async showInputBox<P extends InputBoxParameters>({
    title,
    step,
    totalSteps,
    value,
    prompt,
    validate,
    buttons,
    shouldResume,
  }: P) {
    const disposables: vscode.Disposable[] = [];
    try {
      return await new Promise<string | (P extends { buttons: (infer I)[] } ? I : never)>((resolve, reject) => {
        const input = vscode.window.createInputBox();
        input.title = title;
        input.step = step;
        input.totalSteps = totalSteps;
        input.value = value || '';
        input.prompt = prompt;
        input.buttons = [...(step > 1 ? [vscode.QuickInputButtons.Back] : []), ...(buttons || [])];
        input.ignoreFocusOut = true;

        // Perform initial validation on the provided value (only if not empty)
        let validating = validate && input.value ? validate(input.value) : undefined;

        // Set initial validation message if needed (only for non-empty invalid values)
        if (validating) {
          validating.then((result) => {
            input.validationMessage = result.isValid ? undefined : result.message;
          });
        }

        disposables.push(
          input.onDidTriggerButton((item) => {
            if (item === vscode.QuickInputButtons.Back) {
              reject(InputFlowAction.back);
            } else {
              input.dispose();
              resolve(<any>item);
            }
          }),
          input.onDidAccept(async () => {
            const value = input.value;
            input.enabled = false;
            input.busy = true;

            try {
              // Always validate on accept when validator is provided
              if (validate) {
                const result = validating ? await validating : await validate(value);
                if (result.isValid) {
                  resolve(value);
                  return;
                } else {
                  // Show validation error and re-enable input
                  input.validationMessage = result.message;
                  input.enabled = true;
                  input.busy = false;
                  return;
                }
              } else {
                resolve(value);
                return;
              }
            } finally {
              // Only dispose if we're resolving (successful validation)
              if (input.enabled === false) {
                input.dispose();
              }
            }
          }),
          input.onDidChangeValue(async (text) => {
            if (validate) {
              if (text === '') {
                // For empty strings, clear validation message to show prompt
                input.validationMessage = undefined;
                validating = undefined;
              } else {
                validating = validate(text);
                const validationResult = await validating;
                input.validationMessage = validationResult.isValid ? undefined : validationResult.message;
              }
            }
          }),
          input.onDidHide(() => {
            (async () => {
              reject(shouldResume && (await shouldResume()) ? InputFlowAction.resume : InputFlowAction.cancel);
            })().catch(reject);
          })
        );

        if (this.current) {
          this.current.dispose();
        }
        this.current = input;
        this.current.show();
      });
    } finally {
      disposables.forEach((d) => d.dispose());
    }
  }

  async showQuickPick<T extends vscode.QuickPickItem, P extends QuickPickParameters<T>>({
    title,
    step,
    totalSteps,
    items,
    activeItem,
    placeholder,
    buttons,
    shouldResume,
  }: P) {
    const disposables: vscode.Disposable[] = [];
    try {
      return await new Promise<T | (P extends { buttons: (infer I)[] } ? I : never)>((resolve, reject) => {
        const input = vscode.window.createQuickPick<T>();
        input.title = title;
        input.step = step;
        input.totalSteps = totalSteps;
        input.placeholder = placeholder;
        input.items = items;
        input.ignoreFocusOut = true;
        if (activeItem) {
          input.activeItems = [activeItem];
        }
        input.buttons = [...(step > 1 ? [vscode.QuickInputButtons.Back] : []), ...(buttons || [])];

        disposables.push(
          input.onDidTriggerButton((item) => {
            if (item === vscode.QuickInputButtons.Back) {
              reject(InputFlowAction.back);
            } else {
              input.dispose();
              resolve(<any>item);
            }
          }),
          input.onDidChangeSelection((items) => {
            input.dispose();
            resolve(items[0]);
          }),
          input.onDidHide(() => {
            (async () => {
              reject(shouldResume && (await shouldResume()) ? InputFlowAction.resume : InputFlowAction.cancel);
            })().catch(reject);
          })
        );

        if (this.current) {
          this.current.dispose();
        }
        this.current = input;
        this.current.show();
      });
    } finally {
      disposables.forEach((d) => d.dispose());
    }
  }
}

export enum InputFlowAction {
  back,
  cancel,
  resume,
}

type InputStep<T> = (input: MultiStepInput) => Thenable<InputStep<T> | void>;
