import { SystemNameConfigValidator } from '../startup';
import { ThorgUsernameSimple } from '@thorg/core-shared';

/** [Thorg Username](thorg://notes/oymhwzewnffkk0stcymyssy) */
export class ThorgUsername {
  constructor(public readonly value: string) {
    if (!SystemNameConfigValidator.checkIfValid('Thorg Username', value).isValid) {
      throw Error('Invalid username has been given');
    }
  }

  toSimple(): ThorgUsernameSimple {
    return this.value as ThorgUsernameSimple;
  }
}
