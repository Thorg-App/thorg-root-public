import { VaultApiReply } from './VaultApiReply';

/**
 * Response containing available vault choices for note creation.
 */
export interface VaultChoicesApiReply {
  choices: VaultApiReply[];
}
