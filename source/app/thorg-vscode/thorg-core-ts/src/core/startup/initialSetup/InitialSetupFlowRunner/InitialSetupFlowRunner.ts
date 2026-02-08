import { InitSetupDataFromUserCollector } from '../InitSetupDataFromUserCollector';
import { UserNotifierL1 } from '../../../userIO';
import {
  MachineNameSimple,
  Out,
  OutFactory,
  ThorgUsernameSimple,
  UserNotifierL0,
  Val,
  ValType,
} from '@thorg/core-shared';
import {
  InitSetupDataQuickValidatedStore,
  JavaSetupFlow,
  StartupSetupConfigNoDefaults,
  StartupSetupConfigNoDefaultsStore,
} from './JavaSetupFlow';
import { InitialSetupFlowResult } from './data/InitialSetupFlowResult';

export class InitialSetupFlowRunner {
  private readonly out: Out;

  constructor(
    private readonly setupDataStore: StartupSetupConfigNoDefaultsStore,
    private readonly initSetupStoreL2: InitSetupDataQuickValidatedStore,
    private readonly javaSetupFlow: JavaSetupFlow,
    private readonly initSetupDataFromUserCollector: InitSetupDataFromUserCollector,
    private readonly userNotifierL0: UserNotifierL0,
    private readonly userNotifierL1: UserNotifierL1,
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('InitialSetupFlowRunner');
  }

  async performInitialSetupIfNeeded(): Promise<InitialSetupFlowResult> {
    // When we start out we need to load of what initial data exists.
    const initialSetupDataWithValidation = await this.getQuickValidatedInitialSetupData();

    const preExistingData = initialSetupDataWithValidation.validated;

    if (initialSetupDataWithValidation.passedQuickValidation()) {
      this.out.infoNoWaiting(
        'Initial setup data passed quick validation.',
        new Val(preExistingData, ValType.INITIAL_SETUP_DATA)
      );

      return InitialSetupFlowResult.ready(preExistingData);
    } else {
      return await this.getDataFromUser(preExistingData);
    }
  }

  private async getDataFromUser(preExistingData: StartupSetupConfigNoDefaults) {
    // Get initial setup data from user.
    const setupDataL0 =
      await this.initSetupDataFromUserCollector.getThorgInitialSetupDataFromUser(preExistingData);

    if (setupDataL0 === undefined) {
      // User has cancelled, so we stop the flow here.
      this.userNotifierL1.initSetup_ShowUserHasCancelled();
      return InitialSetupFlowResult.userCancelled();
    }

    // Get java.
    const javaExecutablePath = await this.javaSetupFlow.getJavaExecutablePath(
      setupDataL0.shouldDownloadJava,
      preExistingData.javaExecutablePath
    );

    if (javaExecutablePath === undefined) {
      this.userNotifierL1.initSetup_ShowUserHasCancelled();
      return InitialSetupFlowResult.userCancelled();
    }

    // Write the data into configuration store.
    await this.initSetupStoreL2.writeQuickValidated({
      ...preExistingData,
      javaExecutablePath: javaExecutablePath.toSimple(),
      machineName: setupDataL0.machineName as MachineNameSimple,
      thorgUsername: setupDataL0.thorgUsername as ThorgUsernameSimple,
    });

    // Read the data back, primarily so that any defaults such as server port are filled in.
    const readBack = await this.setupDataStore.readUnchecked();

    return InitialSetupFlowResult.ready(readBack);
  }

  private async getQuickValidatedInitialSetupData() {
    const initDataQuickValidated = await this.initSetupStoreL2.readFilteringToQuickValidated();

    if (initDataQuickValidated.hadValidationIssues()) {
      this.userNotifierL1.initSetup_ShowPreExistingDataHadValidationIssues(initDataQuickValidated.issues);
    }

    return initDataQuickValidated;
  }
}
