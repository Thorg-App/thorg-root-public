import vscode from 'vscode';
import { ValidationResult } from '@thorg/core';

export interface InputBoxParameters {
  title: string;
  step: number;
  totalSteps: number;
  value?: string;
  prompt: string;
  validate?: (value: string) => Promise<ValidationResult>;
  buttons?: vscode.QuickInputButton[];
  shouldResume?: () => Thenable<boolean>;
}

export interface QuickPickParameters<T extends vscode.QuickPickItem> {
  title: string;
  step: number;
  totalSteps: number;
  items: T[];
  activeItem?: T;
  placeholder: string;
  buttons?: vscode.QuickInputButton[];
  shouldResume?: () => Thenable<boolean>;
}

export interface BaseStepDefinition<TState, TValue> {
  title: string;
  getValue: (input: any) => TValue;
  setValue: (state: TState, value: TValue) => void;
  defaultValue?: (state: Partial<TState>) => any;
}

export interface InputStepDefinition<TState> extends BaseStepDefinition<TState, string> {
  type: 'input';
  config: Omit<InputBoxParameters, 'step' | 'totalSteps' | 'value' | 'title'>;
}

export interface QuickPickStepDefinition<TState, T extends vscode.QuickPickItem>
  extends BaseStepDefinition<TState, any> {
  type: 'quickPick';
  config: Omit<QuickPickParameters<T>, 'step' | 'totalSteps' | 'title'>;
}

export type MultiInputStepDefinition<TState> = InputStepDefinition<TState> | QuickPickStepDefinition<TState, any>;
