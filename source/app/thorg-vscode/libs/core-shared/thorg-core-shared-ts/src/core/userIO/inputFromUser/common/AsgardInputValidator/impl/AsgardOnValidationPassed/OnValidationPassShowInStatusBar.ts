import { AsgardOnValidationChange } from '../../AsgardOnValidationChange';
import { AsgardValidationResult } from '../../../data';
import { StatusBar } from '../../../../../outputToUser';

export class OnValidationPassShowInStatusBar implements AsgardOnValidationChange {
  constructor(
    private readonly nameOfInputValue: string,
    private readonly statusBar: StatusBar
  ) {}

  async onValid(validationResult: AsgardValidationResult): Promise<void> {
    this.statusBar.showStatusBarMessage(`✔ - ${this.nameOfInputValue} passed validation.`);
  }

  async onInvalid(validationResult: AsgardValidationResult): Promise<void> {
    this.statusBar.hideStatusBarMessage();
  }
}
