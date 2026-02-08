import { SystemNameConfigValidator } from '../startup';
import { MachineNameSimple } from '@thorg/core-shared';

/**
 * [Machine Name](thorg://notes/e2utao7fadssxpunp5tqy7m) */
export class MachineName {
  constructor(public readonly value: string) {
    if (!SystemNameConfigValidator.checkIfValid('Machine Name', value).isValid) {
      throw Error('Invalid machine name has been given');
    }
  }

  toSimple(): MachineNameSimple {
    return this.value as MachineNameSimple;
  }
}
