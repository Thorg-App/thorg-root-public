import { SystemNameConfigValidator, InitialSetupWizardData } from '@thorg/core';
import { Out, OutFactory, ValError } from '@thorg/core-shared';
import { InitSetupDataFromUserCollector } from '@thorg/core';
import { MultiStepInputRunner } from '../../../userIO';
import { MultiStepInputRunnerImpl } from '../../../userIO/inputFromUser/MultiStepInput/impl/MultiStepInputRunnerImpl';
import { StartupSetupConfigNoDefaults } from '@thorg/core';

const gitUserName = require('git-user-name') as () => string | null;

/**
 * [InitialSetupWizardRunner](thorg://notes/5t83y2om9obgtg7t9080ymv) collects
 * {@link InitialSetupWizardData} data from user.
 *
 * */
export class InitSetupDataFromUserCollectorImpl implements InitSetupDataFromUserCollector {
  private readonly out: Out;

  constructor(private readonly outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('InitialSetupWizardRunner');
  }

  public async getThorgInitialSetupDataFromUser(
    preExistingSettings: StartupSetupConfigNoDefaults
  ): Promise<InitialSetupWizardData | undefined> {
    return this.collectSetupInputs(preExistingSettings);
  }

  private async collectSetupInputs(
    preExistingSettings: StartupSetupConfigNoDefaults
  ): Promise<InitialSetupWizardData | undefined> {
    const builder: MultiStepInputRunner<InitialSetupWizardData> =
      new MultiStepInputRunnerImpl<InitialSetupWizardData>()
        .addInputStep('thorgUsername', {
          title: 'Thorg Initial Setup - Thorg Username',
          prompt:
            'Enter your Thorg Username to enable sharing note metadata across devices. Use the SAME username across devices. Later this will also enable sharing with other users. Your GitHub username is recommended since it\'s already globally unique and consistent. If you do not have GitHub username it is recommended to use your full name in lowercase letters using hyphen like "john-doe"',
          defaultValue: () => preExistingSettings.thorgUsername || this.placeholderThorgUsernameFromGit(),
          validate: (value) => Promise.resolve(SystemNameConfigValidator.checkIfValid('Thorg Username', value)),
          shouldResume: () => Promise.resolve(false),
        })
        .addInputStep('machineName', {
          title: 'Thorg Initial Setup - Machine Name',
          prompt:
            "Enter a Machine Name to identify this device. This name only needs to be unique among YOUR devices, not globally. For example, if you have a laptop and desktop, you could simply name them 'laptop' and 'desktop'. If you replace a device but keep the old one, give the new device a different name (e.g., 'laptop-2'). The primary use case for this is to avoid GIT merge conflicts for the metadata that is attached to your files, (eg. to have separate visitation history files for each device).",
          defaultValue: () => preExistingSettings.machineName || 'machine-1',
          validate: (value) => Promise.resolve(SystemNameConfigValidator.checkIfValid('Machine Name', value)),
          shouldResume: () => Promise.resolve(false),
        })
        .addQuickPickStep(
          'shouldDownloadJava',
          {
            title: 'Thorg Initial Setup - Java Runtime',
            placeholder: 'Java is required for Thorg. Perform one time download automatically?',
            items: [
              {
                label: '$(cloud-download) Yes, download Java (Recommended)',
                description: 'Download and install Java runtime automatically',
                detail: "We'll handle the installation for you (Using OpenJDK separate from system Java)",
              },
              {
                label: "$(x) No, I\'ll provide Java path myself.",
                description: 'Skip automatic download',
                detail: "You'll need to install and configure Java manually before using Thorg",
              },
            ],
            shouldResume: () => Promise.resolve(false),
          },
          (pick) => pick.label.includes('Yes')
        );

    return builder.run();
  }

  private placeholderThorgUsernameFromGit(): string {
    const FALLBACK = '';

    try {
      const gitUsername = gitUserName();

      // Note if this had emojis we will output emojis in placeholder and allow validation to
      // signal to the user to clean them up. This is seen better than stripping the emojis
      // as stripping them could cause user to lose part of meaning of the username, without
      // having a chance to re-add that same meaning without emojis.
      return gitUsername?.trim().toLowerCase().replace(' ', '-') || FALLBACK;
    } catch (e: any) {
      this.out.warnNoWaiting(
        'Failed to get username from GIT for placeholder value, using fallback placeholder',
        new ValError(e)
      );

      // If we failed to get username from git we will just start with empty placeholder.
      return FALLBACK;
    }
  }
}
