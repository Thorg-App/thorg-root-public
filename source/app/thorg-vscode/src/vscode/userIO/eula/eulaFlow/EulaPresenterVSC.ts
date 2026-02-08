import { EulaPresenter, EulaVersion } from '@thorg/core';
import { PathFinder } from '@thorg/core';
import { Out, OutFactory, Val, ValType, ValError } from '@thorg/core-shared';
import { vscodeShowPreview } from '../../outputToUser';

/**
 * VSCode implementation of EULA presenter.
 *
 * This implementation opens the EULA markdown file in the VSCode editor,
 * allowing the user to review the content before making an acceptance decision.
 */
export class EulaPresenterVSC implements EulaPresenter {
  private readonly out: Out;

  constructor(
    private readonly pathFinder: PathFinder,
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('EulaPresenterVSC');
  }

  async showEula(eulaVersion: EulaVersion, previousVersion?: EulaVersion): Promise<void> {
    try {
      const eulaPath = this.pathFinder.eulaMarkdownFilePath();

      this.out.infoNoWaiting(
        'Opening EULA document',
        new Val(eulaPath.path, ValType.FILE_PATH),
        new Val(eulaVersion, ValType.EULA_VERSION)
      );

      await vscodeShowPreview(eulaPath);

      // Note: Files from extension path are automatically readonly in VSCode
    } catch (error) {
      this.out.errorNoWaiting('Failed to open EULA document', new ValError(error));
      throw new Error('Failed to display EULA document', { cause: error });
    }
  }
}
