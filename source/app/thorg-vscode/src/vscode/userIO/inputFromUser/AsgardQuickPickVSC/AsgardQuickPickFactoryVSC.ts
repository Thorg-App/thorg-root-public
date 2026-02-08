import { AsgardQuickPickFactory, AsgardQuickPickConfig, AsgardQuickPick } from '@thorg/core-shared';
import { AsgardQuickPickVSC } from './AsgardQuickPickVSC';

/**
 * VSCode implementation of AsgardQuickPickFactory.
 *
 * Creates configured AsgardQuickPick instances backed by VSCode's QuickPick API.
 *
 * This factory has no dependencies and can be instantiated directly where needed.
 */
export class AsgardQuickPickFactoryVSC implements AsgardQuickPickFactory {
  /**
   * Create a new QuickPick instance with the given configuration.
   *
   * The returned instance:
   * - Can be reused for multiple show() calls
   * - Must be disposed when done
   * - Is strongly typed based on TData
   *
   * @param config - Configuration for QuickPick appearance and behavior
   * @returns A new AsgardQuickPick instance
   *
   * @example
   * ```typescript
   * const factory = new AsgardQuickPickFactoryVSC();
   * const picker = factory.create<string>({
   *   title: 'Choose an option',
   *   placeholder: 'Type to filter...'
   * });
   *
   * const result = await picker.show([
   *   { label: 'Option 1', data: 'opt1' },
   *   { label: 'Option 2', data: 'opt2' }
   * ]);
   *
   * if (result) {
   *   console.log('Selected:', result.data);
   * }
   *
   * picker.dispose();
   * ```
   */
  create<TData>(config: AsgardQuickPickConfig): AsgardQuickPick<TData> {
    return new AsgardQuickPickVSC<TData>(config);
  }
}
