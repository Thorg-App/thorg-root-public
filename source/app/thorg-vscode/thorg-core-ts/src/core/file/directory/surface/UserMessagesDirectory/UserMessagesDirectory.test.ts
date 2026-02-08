import { describe, it, expect } from 'vitest';
import { UserMessagesDirectory, UserMessagesDirectoryImpl } from './';
import { NotUnderSCMHomeDirectoryImpl } from '../NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectoryImpl';
import { HomeDirectoryImpl } from '../HomeDirectory/HomeDirectoryImpl';
import { PlatformDetector } from '../../../../util/platform/PlatformDetector';
import * as os from 'os';
import * as path from 'path';

describe('UserMessagesDirectory', () => {
  describe('NAME constant', () => {
    it('should be user-messages', () => {
      expect(UserMessagesDirectory.NAME).toBe('user-messages');
    });
  });

  describe('Path resolution', () => {
    it('should resolve to correct path under NotUnderSCMHomeDirectory', () => {
      // GIVEN
      const homeDir = os.homedir();
      const homeDirectory = HomeDirectoryImpl.realHomeDir();
      const homeThorgDir = homeDirectory.thorgHomeDirectory;
      const notUnderScm = new NotUnderSCMHomeDirectoryImpl(homeThorgDir);

      // WHEN
      const userMessagesDir = new UserMessagesDirectoryImpl(notUnderScm);

      // THEN
      const expectedPath = PlatformDetector.isWindows()
        ? path.join(homeDir, '.thorg', 'not-under-scm', 'user-messages')
        : `${homeDir}/.thorg/not-under-scm/user-messages`;
      expect(userMessagesDir.path.path).toBe(expectedPath);
    });

    it('should be accessible via NotUnderSCMHomeDirectory.userMessages', () => {
      // GIVEN
      const homeDirectory = HomeDirectoryImpl.realHomeDir();
      const homeThorgDir = homeDirectory.thorgHomeDirectory;
      const notUnderScm = new NotUnderSCMHomeDirectoryImpl(homeThorgDir);

      // WHEN
      const userMessagesDir = notUnderScm.userMessages;

      // THEN
      expect(userMessagesDir).toBeInstanceOf(UserMessagesDirectoryImpl);
      expect(userMessagesDir.path.path).toContain('user-messages');
    });
  });

  describe('Directory operations', () => {
    it('should support resolve for creating file paths', () => {
      // GIVEN
      const homeDirectory = HomeDirectoryImpl.realHomeDir();
      const homeThorgDir = homeDirectory.thorgHomeDirectory;
      const notUnderScm = new NotUnderSCMHomeDirectoryImpl(homeThorgDir);
      const userMessagesDir = notUnderScm.userMessages;

      // WHEN
      const filePath = userMessagesDir.resolve('test.md');

      // THEN
      const expectedSuffix = PlatformDetector.isWindows()
        ? 'user-messages\\test.md'
        : 'user-messages/test.md';
      expect(filePath.path).toContain(expectedSuffix);
    });
  });
});
