import { describe, it, expect, beforeEach, vi } from 'vitest';
import * as vscode from 'vscode';
import { resetMockConfiguration } from '../../../test-setup/vscode-vitest-setup';
import { VSCodeConfigurationStoreBase, ConfigurationMapping } from './VSCodeConfigurationStoreBase';
import { ConfigurationSectionKey, KeyInConfigurationSection } from '@thorg/core-shared';

// Test data interface
interface TestData {
  stringField: string;
  numberField: number;
  booleanField: boolean;
}

// Test store interface
interface TestDataStore {
  readUnchecked(): Promise<TestData>;

  writeUnchecked(data: TestData): Promise<void>;
}

// Concrete implementation for testing
class TestVSCodeConfigurationStore extends VSCodeConfigurationStoreBase<TestData> {
  private static readonly TEST_SECTION = 'test.section' as ConfigurationSectionKey;

  protected getConfigurationSectionKey(): ConfigurationSectionKey {
    return TestVSCodeConfigurationStore.TEST_SECTION;
  }

  protected getConfigurationMapping(): ConfigurationMapping<TestData> {
    return {
      stringField: {
        configKey: 'stringKey' as KeyInConfigurationSection,
        defaultValue: 'defaultString',
      },
      numberField: {
        configKey: 'numberKey' as KeyInConfigurationSection,
        defaultValue: 42,
      },
      booleanField: {
        configKey: 'booleanKey' as KeyInConfigurationSection,
        defaultValue: false,
      },
    };
  }

  protected getConfigurationTarget(): vscode.ConfigurationTarget {
    return vscode.ConfigurationTarget.Workspace;
  }
}

describe('VSCodeConfigurationStoreBase', () => {
  let store: TestVSCodeConfigurationStore;

  beforeEach(() => {
    resetMockConfiguration();
    vi.clearAllMocks();
    store = new TestVSCodeConfigurationStore();
  });

  describe('readUnchecked', () => {
    it('should return default values when configuration is empty', async () => {
      // GIVEN: No configuration set

      // WHEN: Reading data
      const result = await store.readUnchecked();

      // THEN: Should return default values from mapping
      expect(result).toEqual({
        stringField: 'defaultString',
        numberField: 42,
        booleanField: false,
      });
    });

    it('should return configured values when they exist', async () => {
      // GIVEN: Configuration has all values set
      const config = vscode.workspace.getConfiguration('test.section');
      await config.update('stringKey', 'configuredString');
      await config.update('numberKey', 100);
      await config.update('booleanKey', true);

      // WHEN: Reading data
      const result = await store.readUnchecked();

      // THEN: Should return configured values
      expect(result).toEqual({
        stringField: 'configuredString',
        numberField: 100,
        booleanField: true,
      });
    });

    it('should return mixed configured and default values', async () => {
      // GIVEN: Only some values are configured
      const config = vscode.workspace.getConfiguration('test.section');
      await config.update('stringKey', 'partialConfig');
      // numberField and booleanField remain unconfigured

      // WHEN: Reading data
      const result = await store.readUnchecked();

      // THEN: Should return configured value and defaults
      expect(result).toEqual({
        stringField: 'partialConfig',
        numberField: 42, // default
        booleanField: false, // default
      });
    });

    it('should handle zero and falsy values correctly', async () => {
      // GIVEN: Configuration has falsy but valid values
      const config = vscode.workspace.getConfiguration('test.section');
      await config.update('stringKey', ''); // empty string
      await config.update('numberKey', 0); // zero
      await config.update('booleanKey', false); // false

      // WHEN: Reading data
      const result = await store.readUnchecked();

      // THEN: Should return the falsy values, not defaults
      expect(result).toEqual({
        stringField: '',
        numberField: 0,
        booleanField: false,
      });
    });

    it('should call getConfiguration with correct section', async () => {
      // WHEN: Reading data
      await store.readUnchecked();

      // THEN: Should call getConfiguration with test section
      expect(vscode.workspace.getConfiguration).toHaveBeenCalledWith('test.section');
    });
  });

  describe('writeUnchecked', () => {
    it('should write all fields to workspace configuration', async () => {
      // GIVEN: Data to write
      const dataToWrite: TestData = {
        stringField: 'testString',
        numberField: 999,
        booleanField: true,
      };

      // WHEN: Writing data
      await store.writeUnchecked(dataToWrite);

      // THEN: Configuration should be updated with workspace target
      const config = vscode.workspace.getConfiguration('test.section');

      expect(config.update).toHaveBeenCalledWith('stringKey', 'testString', vscode.ConfigurationTarget.Workspace);

      expect(config.update).toHaveBeenCalledWith('numberKey', 999, vscode.ConfigurationTarget.Workspace);

      expect(config.update).toHaveBeenCalledWith('booleanKey', true, vscode.ConfigurationTarget.Workspace);

      expect(config.update).toHaveBeenCalledTimes(3);
    });

    it('should handle default values correctly', async () => {
      // GIVEN: Data with default values
      const defaultData: TestData = {
        stringField: 'defaultString',
        numberField: 42,
        booleanField: false,
      };

      // WHEN: Writing default values
      await store.writeUnchecked(defaultData);

      // THEN: Should still write them explicitly
      const config = vscode.workspace.getConfiguration('test.section');

      expect(config.update).toHaveBeenCalledWith(
        'stringKey',
        'defaultString',
        vscode.ConfigurationTarget.Workspace
      );

      expect(config.update).toHaveBeenCalledWith('numberKey', 42, vscode.ConfigurationTarget.Workspace);

      expect(config.update).toHaveBeenCalledWith('booleanKey', false, vscode.ConfigurationTarget.Workspace);
    });

    it('should handle falsy values correctly', async () => {
      // GIVEN: Data with falsy values
      const falsyData: TestData = {
        stringField: '',
        numberField: 0,
        booleanField: false,
      };

      // WHEN: Writing falsy values
      await store.writeUnchecked(falsyData);

      // THEN: Should write the falsy values explicitly
      const config = vscode.workspace.getConfiguration('test.section');

      expect(config.update).toHaveBeenCalledWith('stringKey', '', vscode.ConfigurationTarget.Workspace);

      expect(config.update).toHaveBeenCalledWith('numberKey', 0, vscode.ConfigurationTarget.Workspace);

      expect(config.update).toHaveBeenCalledWith('booleanKey', false, vscode.ConfigurationTarget.Workspace);
    });

    it('should call getConfiguration with correct section', async () => {
      // GIVEN: Data to write
      const data: TestData = {
        stringField: 'test',
        numberField: 123,
        booleanField: true,
      };

      // WHEN: Writing data
      await store.writeUnchecked(data);

      // THEN: Should call getConfiguration with test section
      expect(vscode.workspace.getConfiguration).toHaveBeenCalledWith('test.section');
    });
  });

  describe('read-write roundtrip scenarios', () => {
    it('should successfully roundtrip data through write and read', async () => {
      // GIVEN: Data to write
      const originalData: TestData = {
        stringField: 'roundtripTest',
        numberField: 777,
        booleanField: true,
      };

      // WHEN: Writing then reading data
      await store.writeUnchecked(originalData);
      const readData = await store.readUnchecked();

      // THEN: Read data should match written data
      expect(readData).toEqual(originalData);
    });

    it('should handle multiple sequential writes and reads', async () => {
      // GIVEN: Multiple data sets
      const data1: TestData = {
        stringField: 'first',
        numberField: 111,
        booleanField: true,
      };

      const data2: TestData = {
        stringField: 'second',
        numberField: 222,
        booleanField: false,
      };

      // WHEN: Writing and reading multiple times
      await store.writeUnchecked(data1);
      const read1 = await store.readUnchecked();

      await store.writeUnchecked(data2);
      const read2 = await store.readUnchecked();

      // THEN: Each read should match its corresponding write
      expect(read1).toEqual(data1);
      expect(read2).toEqual(data2);
    });

    it('should work correctly with defaults in roundtrip', async () => {
      // GIVEN: Start with empty config (defaults)
      const defaultRead = await store.readUnchecked();

      // WHEN: Write the defaults back explicitly then read again
      await store.writeUnchecked(defaultRead);
      const secondRead = await store.readUnchecked();

      // THEN: Both reads should be identical and use defaults
      expect(defaultRead).toEqual({
        stringField: 'defaultString',
        numberField: 42,
        booleanField: false,
      });
      expect(secondRead).toEqual(defaultRead);
    });
  });

  describe('configuration section behavior', () => {
    it('should use correct configuration section for read operations', async () => {
      // WHEN: Reading data
      await store.readUnchecked();

      // THEN: Should call getConfiguration with correct section
      expect(vscode.workspace.getConfiguration).toHaveBeenCalledWith('test.section');
    });

    it('should use correct configuration section for write operations', async () => {
      // GIVEN: Data to write
      const data: TestData = {
        stringField: 'test',
        numberField: 123,
        booleanField: true,
      };

      // WHEN: Writing data
      await store.writeUnchecked(data);

      // THEN: Should call getConfiguration with correct section
      expect(vscode.workspace.getConfiguration).toHaveBeenCalledWith('test.section');
    });

    it('should get configuration for each operation independently', async () => {
      // GIVEN: Clear any previous calls
      vi.clearAllMocks();

      // WHEN: Performing read and write operations
      await store.readUnchecked();
      await store.writeUnchecked({
        stringField: 'test',
        numberField: 123,
        booleanField: true,
      });

      // THEN: Should call getConfiguration for each operation
      expect(vscode.workspace.getConfiguration).toHaveBeenCalledTimes(2);
      expect(vscode.workspace.getConfiguration).toHaveBeenCalledWith('test.section');
    });
  });
});
