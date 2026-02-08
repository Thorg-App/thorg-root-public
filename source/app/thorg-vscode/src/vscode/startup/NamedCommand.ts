/**
 * - [NamedCommand](thorg://notes/1z8gts0baals7almp6h0ppm)
 *   - [How to add new NamedCommand](thorg://notes/mmeyjg4z1yk418hsupxolo0) - Look at this when adding new commands as we have automatic modification of package.json for command modification.
 *
 * NamedCommand abstraction for commands available in the command palette.
 * The 'id' field must start with 'thorg.' prefix.
 *
 * @AnchorPoint("anchor_point.ha1wFG5XE41ttBjTO3ZjH6FN")
 * */
export interface NamedCommand {
  id: string;
  func: () => Promise<void>;

  /**
   * [NamedCommand.isDevOnly](thorg://notes/rdmlk70j2qmsyfm37shgi19)
   *
   * Marks this command as development-only. When true, the command will be hidden from the
   * command palette unless the user enables THORG development mode.
   *
   * To make dev commands visible:
   * 1. Open VSCode Settings (Cmd/Ctrl + ,)
   * 2. Search for "thorg development"
   * 3. Enable "Thorg: Development Mode"
   *
   * Or add to settings.json:
   * ```json
   * {
   *   "thorg.developmentMode": true
   * }
   * ```
   *
   * Dev commands are still registered and can be invoked programmatically,
   * but won't appear in the command palette for end users.
   *
   * ### To set this to true
   * Add the following to your command class.
   * ```
   *   get isDevOnly(): boolean {
   *     return true;
   *   }
   * ```
   *
   * @AnchorPoint("anchor_point.B3VeOxXhDHRPSJPSX6ntNaSQ")
   */
  isDevOnly?: boolean;
}

export class NamedCommandImpl implements NamedCommand {
  id: string;
  func: () => Promise<void>;
  isDevOnly?: boolean;

  constructor(id: string, func: () => Promise<void>, isDevOnly?: boolean) {
    this.id = id;
    this.func = func;
    this.isDevOnly = isDevOnly;
  }
}
