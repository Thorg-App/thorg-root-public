import vscode from 'vscode';
import { MultiStepInput, InputFlowAction } from './MultiStepInput';
import {
  MultiInputStepDefinition,
  InputStepDefinition,
  QuickPickStepDefinition,
  InputBoxParameters,
  QuickPickParameters,
} from './MultiInputStepDefinition';
import { MultiStepInputRunner } from '../MultiStepInputRunner';

export class MultiStepInputRunnerImpl<TState extends Record<string, any>> implements MultiStepInputRunner<TState> {
  private steps: MultiInputStepDefinition<TState>[] = [];

  addInputStep<K extends keyof TState>(
    key: K,
    config: Omit<InputBoxParameters, 'step' | 'totalSteps' | 'value'> & {
      defaultValue?: (state: Partial<TState>) => string;
    }
  ): this {
    const stepDef: InputStepDefinition<TState> = {
      type: 'input',
      title: config.title,
      config: {
        prompt: config.prompt,
        validate: config.validate,
        buttons: config.buttons,
        shouldResume: config.shouldResume,
      },
      getValue: (value: string) => value as TState[K],
      setValue: (state, value) => {
        (state as any)[key] = value;
      },
      defaultValue: config.defaultValue,
    };

    this.steps.push(stepDef);
    return this;
  }

  addQuickPickStep<K extends keyof TState, T extends vscode.QuickPickItem>(
    key: K,
    config: Omit<QuickPickParameters<T>, 'step' | 'totalSteps'> & {
      defaultValue?: (state: Partial<TState>) => T;
    },
    transformer: (pick: T) => TState[K]
  ): this {
    const stepDef: QuickPickStepDefinition<TState, T> = {
      type: 'quickPick',
      title: config.title,
      config: {
        items: config.items,
        activeItem: config.activeItem,
        placeholder: config.placeholder,
        buttons: config.buttons,
        shouldResume: config.shouldResume,
      },
      getValue: transformer,
      setValue: (state, value) => {
        (state as any)[key] = value;
      },
      defaultValue: config.defaultValue,
    };

    this.steps.push(stepDef);
    return this;
  }

  async run(initialState?: Partial<TState>): Promise<TState | undefined> {
    const state: Partial<TState> = initialState || {};
    const totalSteps = this.steps.length;

    let currentStepIndex = 0;

    while (currentStepIndex < this.steps.length) {
      const step = this.steps[currentStepIndex];
      const stepNumber = currentStepIndex + 1;

      try {
        const input = new MultiStepInput();

        if (step.type === 'input') {
          const defaultVal = step.defaultValue ? step.defaultValue(state) : '';

          const value = await input.showInputBox({
            title: step.title,
            step: stepNumber,
            totalSteps,
            value: defaultVal,
            prompt: step.config.prompt,
            validate: step.config.validate,
            buttons: step.config.buttons,
            shouldResume: step.config.shouldResume,
          });

          step.setValue(state as TState, step.getValue(value));
        } else if (step.type === 'quickPick') {
          const pick = await input.showQuickPick({
            title: step.title,
            step: stepNumber,
            totalSteps,
            items: step.config.items,
            activeItem: step.config.activeItem || (step.defaultValue ? step.defaultValue(state) : undefined),
            placeholder: step.config.placeholder,
            buttons: step.config.buttons,
            shouldResume: step.config.shouldResume,
          });

          step.setValue(state as TState, step.getValue(pick));
        }

        currentStepIndex++;
      } catch (err) {
        if (err === InputFlowAction.back && currentStepIndex > 0) {
          currentStepIndex--;
          continue;
        }
        return undefined;
      }
    }

    return state as TState;
  }
}
