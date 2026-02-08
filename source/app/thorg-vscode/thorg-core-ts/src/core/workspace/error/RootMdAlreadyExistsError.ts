import { ThorgBaseError, Val, ValType } from '@thorg/core-shared';

/**
 * Error thrown when attempting to initialize a workspace but root.md already exists
 * at the vault path.
 */
export class RootMdAlreadyExistsError extends ThorgBaseError {
  constructor(vaultPath: string) {
    super({
      message: 'Cannot initialize workspace: root.md already exists at vault path.',
      values: [new Val(vaultPath, ValType.FILE_PATH, 'vaultPath')],
    });
    this.name = RootMdAlreadyExistsError.name;
    Object.setPrototypeOf(this, RootMdAlreadyExistsError.prototype);
  }
}
