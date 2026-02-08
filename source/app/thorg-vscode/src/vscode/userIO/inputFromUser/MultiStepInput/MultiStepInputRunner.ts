import vscode from 'vscode';
import { InputBoxParameters, QuickPickParameters } from './impl/MultiInputStepDefinition';

/**
 * Interface for running multi-step input workflows in VSCode.
 * Provides fluent API for building sequential input steps with navigation support.
 *
 * @template TState - The state object type that accumulates data from all steps
 */
export interface MultiStepInputRunner<TState extends Record<string, any>> {
  /**
   * Adds an input box step that collects text input from the user.
   * The collected value is stored in the state object under the specified key.
   *
   * @template K - The key type from TState where the input value will be stored
   * @param key - The property key in the state object to store the input value
   * @param config - Configuration for the input box step, excluding runtime parameters
   * @returns this instance for method chaining
   */
  addInputStep<K extends keyof TState>(
    key: K,
    config: Omit<InputBoxParameters, 'step' | 'totalSteps' | 'value'> & {
      defaultValue?: (state: Partial<TState>) => string;
    }
  ): this;

  /**
   * Adds a quick pick step that presents selectable options to the user.
   * The selected item is transformed and stored in the state object under the specified key.
   *
   * @template K - The key type from TState where the transformed value will be stored
   * @template T - The type of quick pick items extending vscode.QuickPickItem
   * @param key - The property key in the state object to store the transformed value
   * @param config - Configuration for the quick pick step, excluding runtime parameters
   * @param transformer - Function to transform the selected item to the target type
   * @returns this instance for method chaining
   */
  addQuickPickStep<K extends keyof TState, T extends vscode.QuickPickItem>(
    key: K,
    config: Omit<QuickPickParameters<T>, 'step' | 'totalSteps'> & {
      defaultValue?: (state: Partial<TState>) => T;
    },
    transformer: (pick: T) => TState[K]
  ): this;

  /**
   * Executes the configured multi-step workflow.
   * Users can navigate forward/backward through steps and cancel the entire flow.
   *
   * @param initialState - Optional initial state to merge with collected values
   * @returns Promise that resolves to the complete state object if successful, undefined if cancelled
   */
  run(initialState?: Partial<TState>): Promise<TState | undefined>;
}
