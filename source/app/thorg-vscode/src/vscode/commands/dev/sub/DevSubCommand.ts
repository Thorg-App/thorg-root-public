/**
 * Interface for development subcommands that don't pollute package.json.
 * These commands are executed through the main thorg.dev.runDevSubCommand.
 *
 * Refer to [RunDevSubCommand](thorg://notes/ka9izjab2wfhhxfq4gxw015) for more info.
 *
 * Name new subcommands using DSC suffix like
 * ```
 *   AsgardQuickPickExampleDSC implements DevSubCommand
 * ```
 */
export interface DevSubCommand {
  uniqueName: string;
  description?: string;
  func: () => Promise<void>;
}
