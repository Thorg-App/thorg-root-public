/**
 * Generic QuickPick abstraction for selecting from a list of choices.
 *
 * This provides a simple, VSCode-agnostic interface for presenting users
 * with a list of options and waiting for their selection.
 *
 * Unlike ThorgQuickPick (which is server-specific with dynamic search),
 * this is for simple selection from a predetermined set of choices.
 *
 * Usage pattern:
 * 1. Create instance via factory with configuration
 * 2. Call show() with choices as needed
 * 3. Await the returned promise for user's selection
 * 4. Dispose when done (use try-finally to ensure cleanup)
 *
 * Example:
 * See AsgardQuickPickExampleDSC for a complete working example showing
 * how to use AsgardQuickPick with custom data types (Fruit selection).
 * Run "Thorg: Run Dev SubCommand" → "AsgardQuickPick Example" to try it.
 *
 * Default behavior:
 * - alwaysShow = false: allows VSCode filtering based on user input
 * - matchOnDetail = true: matches on detail text as well as label
 * - matchOnDescription = true: matches on description text as well as label
 * - canSelectMany = false: single selection only
 */
export interface AsgardQuickPick<TData> {
  /**
   * Show the QuickPick with given choices and wait for user selection.
   *
   * This method can be called multiple times on the same instance with
   * different choice sets, making the instance reusable.
   *
   * @param choices - Array of choices to display
   * @returns Promise resolving to selected choice, or null if dismissed
   */
  show(choices: Array<AsgardQuickPickChoice<TData>>): Promise<AsgardQuickPickChoice<TData> | null>;

  /**
   * Dispose of the QuickPick and clean up resources.
   * Always call this in a finally block when you're done with the instance.
   */
  dispose(): void;
}

/**
 * Factory for creating AsgardQuickPick instances.
 */
export interface AsgardQuickPickFactory {
  /**
   * Create a new QuickPick instance with the given configuration.
   * The returned instance can be reused for multiple show() calls.
   *
   * @param config - Configuration for the QuickPick appearance and behavior
   * @returns A new AsgardQuickPick instance
   */
  create<TData>(config: AsgardQuickPickConfig): AsgardQuickPick<TData>;
}

export interface AsgardQuickPickChoice<TData> {
  /**
   * The main text displayed for this choice
   */
  label: string;

  /**
   * Optional secondary text displayed after the label (right-aligned, grayed out)
   */
  description?: string;

  /**
   * Optional detailed text displayed below the label (on a second line)
   */
  detail?: string;

  /**
   * The actual data payload associated with this choice
   */
  data: TData;

  /**
   * Whether this item should be initially selected (if supporting pre-selection)
   */
  picked?: boolean;
}

export interface AsgardQuickPickConfig {
  /**
   * Title shown at the top of the QuickPick
   */
  title: string;

  /**
   * Placeholder text shown in the input box when empty
   */
  placeholder?: string;

  /**
   * Whether the QuickPick should stay open when focus is lost.
   * When true, user must explicitly dismiss with Esc or make a selection.
   * When false, QuickPick closes when user clicks outside.
   *
   * Default: true (recommended for most use cases)
   */
  ignoreFocusOut?: boolean;
}