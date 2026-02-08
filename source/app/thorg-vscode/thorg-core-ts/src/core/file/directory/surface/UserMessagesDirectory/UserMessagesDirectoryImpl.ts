import { Directory } from '../../Directory';
import { NotUnderSCMHomeDirectory } from '../NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectory';
import { UserMessagesDirectory } from './UserMessagesDirectory';

export class UserMessagesDirectoryImpl extends Directory implements UserMessagesDirectory {
  readonly __brand = UserMessagesDirectory.BRAND;

  constructor(parentDir: NotUnderSCMHomeDirectory) {
    super(parentDir.resolve(UserMessagesDirectory.NAME));
  }
}
