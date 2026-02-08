import { StartupSetupConfigNoDefaults } from '../../data/StartupSetupConfigNoDefaults';
import { SystemNameConfigValidator } from '../../../../../data';
import { AsgardFile } from '../../../../../../../file';
import { InitSetupDataQuickValidated } from '../../data/InitSetupDataQuickValidated';
import { ThorgCoreConstants } from '../../../../../../../ThorgCoreConstants';
import { JavaExecutablePathSimple, MachineNameSimple, ThorgUsernameSimple } from '@thorg/core-shared';

const configSection = ThorgCoreConstants.VSCode.ConfigV2.Sections.StartupSetup.PreProperties;

export class InitSetupPersistableFilteringValidator {
  async onlyAllowValidValuesThroughQuickValidation(
    raw: StartupSetupConfigNoDefaults
  ): Promise<InitSetupDataQuickValidated> {
    const copy = {
      ...raw,
    };
    const issues: ValidationIssue[] = [];

    await this.validateMachineName(copy, issues);
    await this.validateUserName(copy, issues);
    await this.quickValidateJavaExecutable(copy, issues);

    return new InitSetupDataQuickValidated(copy, issues);
  }

  /**
   // We do a basic check here to avoid spawning a process to run `java -version` check.
   *  */
  private async quickValidateJavaExecutable(raw: StartupSetupConfigNoDefaults, issues: ValidationIssue[]) {
    // Sanity check that the path is present.
    if (!raw.javaExecutablePath) {
      issues.push(new ValidationIssue('Java executable path is missing'));
      return;
    }

    // If it's present, check if its executable.
    const isExecutable = await AsgardFile.fromPathStr(raw.javaExecutablePath).isExecutableAsync();

    if (!isExecutable) {
      raw.javaExecutablePath = configSection.JavaExecutablePath.Config.default as JavaExecutablePathSimple;

      issues.push(
        new ValidationIssue(
          `Java executable path is not valid or not executable, path found="${raw.javaExecutablePath}"`
        )
      );
    }
  }

  private async validateUserName(raw: StartupSetupConfigNoDefaults, issues: ValidationIssue[]) {
    const validationResult = SystemNameConfigValidator.checkIfValid('Thorg Username', raw.thorgUsername);

    if (!validationResult.isValid) {
      raw.thorgUsername = configSection.ThorgUsername.Config.default as ThorgUsernameSimple;

      issues.push(new ValidationIssue(`Thorg username did not pass validation: ${validationResult.message}`));
    }
  }

  private async validateMachineName(raw: StartupSetupConfigNoDefaults, issues: ValidationIssue[]) {
    const validationResult = SystemNameConfigValidator.checkIfValid('Machine Name', raw.machineName);
    if (!validationResult.isValid) {
      raw.machineName = configSection.MachineName.Config.default as MachineNameSimple;

      issues.push(new ValidationIssue(`Machine name did not pass validation: ${validationResult.message}`));
    }
  }
}

export class ValidationIssue {
  constructor(public readonly message: string) {}
}
