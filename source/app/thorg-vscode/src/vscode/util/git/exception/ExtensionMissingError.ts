import { ThorgBaseError, ThorgErrorOptions, UserMessage, Val, ValType } from '@thorg/core-shared';

export enum MissingExtensionType {
  GIT = 'vscode.git',
}

export interface ExtensionMissingErrorOptions extends ThorgErrorOptions {
  extensionType: MissingExtensionType;
  userMessage: UserMessage;
}

export class ExtensionMissingError extends ThorgBaseError {
  public readonly extensionType: MissingExtensionType;
  public readonly userMessage: UserMessage;

  constructor(opts: ExtensionMissingErrorOptions) {
    super({
      message: opts.message,
      cause: opts.cause,
      values: opts.values,
    });

    this.userMessage = opts.userMessage;
    this.name = ExtensionMissingError.name;
    this.extensionType = opts.extensionType;

    Object.setPrototypeOf(this, ExtensionMissingError.prototype);
  }

  static createForGitExtension(): ExtensionMissingError {
    return new ExtensionMissingError({
      message: 'Git extension is not available or not properly loaded',
      userMessage: new UserMessage(
        "Cannot determine which files are modified because the Git extension is not available. To enable it: Open Extensions (Ctrl+Shift+X / Cmd+Shift+X), search for '@builtin git', and click 'Enable' on the Git extension.",
        []
      ),
      extensionType: MissingExtensionType.GIT,
      values: [new Val(MissingExtensionType.GIT, ValType.COMMAND_ID, 'expectedExtensionId')],
    });
  }
}
