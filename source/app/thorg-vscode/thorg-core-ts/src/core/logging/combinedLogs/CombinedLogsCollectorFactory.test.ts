import { describe, it, expect } from 'vitest';
import { CombinedLogsCollectorFactory } from './CombinedLogsCollectorFactory';
import { Directory } from '../../file/directory/Directory';
import { AbsoluteFilePath } from '../../file/path/AbsoluteFilePath';
import { NoOpOutFactory } from '@thorg/core-shared';
import { HomeThorgLogsDirectory } from '../../file/directory/surface/PreInitLogDirectory/HomeThorgLogsDirectory';
import { WorkspaceLogsDirectory } from '../../file/directory/surface/WorkspaceLogsDirectory/WorkspaceLogsDirectory';
import { HomeThorgLogsDirectoryImpl } from '../../file/directory/surface/PreInitLogDirectory/HomeThorgLogsDirectoryImpl';
import { WorkspaceLogsDirectoryImpl } from '../../file/directory/surface/WorkspaceLogsDirectory/WorkspaceLogsDirectoryImpl';
import { NotUnderSCMHomeDirectoryImpl } from '../../file/directory/surface/NotUnderSCMHomeDirectory/NotUnderSCMHomeDirectoryImpl';
import { HomeThorgDirectoryImpl } from '../../file/directory/surface/HomeThorgDirectory/HomeThorgDirectoryImpl';
import { HomeDirectoryImpl } from '../../file/directory/surface/HomeDirectory/HomeDirectoryImpl';
import { DirectoryThorgWorkspaceTmpImpl } from '../../file/directory/specific/DirectoryThorgWorkspaceTmp/DirectoryThorgWorkspaceTmpImpl';
import { TestPaths } from '../../../testUtil/path';

describe('CombinedLogsCollectorFactory', () => {
  describe('GIVEN factory create method with standard directories', () => {
    it('THEN should create fully configured CombinedLogsCollectorImpl', () => {
      // GIVEN
      const fakeHomeDir = HomeDirectoryImpl.realHomeDir();
      const homeThorgDir = new HomeThorgDirectoryImpl(fakeHomeDir);
      const notUnderScmDir = new NotUnderSCMHomeDirectoryImpl(homeThorgDir);
      const homeLogsDir = new HomeThorgLogsDirectoryImpl(notUnderScmDir);

      const workspaceLogsDir = new WorkspaceLogsDirectoryImpl(
        new DirectoryThorgWorkspaceTmpImpl(new AbsoluteFilePath(TestPaths.join(TestPaths.workspace(), '.thorg', 'tmp')))
      );
      const outFactory = NoOpOutFactory.INSTANCE;

      // WHEN
      const collector = CombinedLogsCollectorFactory.create(homeLogsDir, workspaceLogsDir, outFactory);

      // THEN
      expect(collector).toBeDefined();
      expect(collector.collect).toBeInstanceOf(Function);
    });
  });

  describe('GIVEN factory createInternal method', () => {
    it('THEN should create fully configured CombinedLogsCollectorImpl with custom directories', () => {
      // GIVEN
      const logDir = new Directory(new AbsoluteFilePath(TestPaths.custom('tmp', 'logs')));
      const outFactory = NoOpOutFactory.INSTANCE;

      // WHEN
      const collector = CombinedLogsCollectorFactory.createInternal([logDir], outFactory);

      // THEN
      expect(collector).toBeDefined();
      expect(collector.collect).toBeInstanceOf(Function);
    });
  });

  describe('GIVEN multiple log directories', () => {
    it('THEN should accept and configure with all directories', () => {
      // GIVEN
      const logDir1 = new Directory(new AbsoluteFilePath(TestPaths.custom('tmp', 'logs1')));
      const logDir2 = new Directory(new AbsoluteFilePath(TestPaths.custom('tmp', 'logs2')));
      const outFactory = NoOpOutFactory.INSTANCE;

      // WHEN
      const collector = CombinedLogsCollectorFactory.createInternal([logDir1, logDir2], outFactory);

      // THEN
      expect(collector).toBeDefined();
    });
  });

  describe('GIVEN createInternal with different directories', () => {
    it('THEN should create independent collector instances', () => {
      // GIVEN
      const logDir = new Directory(new AbsoluteFilePath(TestPaths.custom('tmp', 'logs')));
      const outFactory = NoOpOutFactory.INSTANCE;

      // WHEN
      const collector1 = CombinedLogsCollectorFactory.createInternal([logDir], outFactory);
      const collector2 = CombinedLogsCollectorFactory.createInternal([logDir], outFactory);

      // THEN
      expect(collector1).toBeDefined();
      expect(collector2).toBeDefined();
      // Both should be independent instances
      expect(collector1).not.toBe(collector2);
    });
  });
});
