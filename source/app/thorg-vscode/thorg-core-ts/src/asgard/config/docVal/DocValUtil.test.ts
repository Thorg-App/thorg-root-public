import { describe, it, expect } from 'vitest';
import { DocValUtil } from './DocValUtil';

describe('DocValUtil', () => {
  describe('GIVEN an object with field and _doc field', () => {
    describe('WHEN extracting a DocVal', () => {
      it('THEN should return DocVal with value and documentation', () => {
        // GIVEN
        const obj = {
          vaults: { 'notes': {}, 'work': {} },
          vaults_doc: 'Map of vault paths',
        };

        // WHEN
        const result = DocValUtil.extract<Record<string, unknown>>(obj, 'vaults');

        // THEN
        expect(result.val).toEqual({ 'notes': {}, 'work': {} });
        expect(result.doc).toBe('Map of vault paths');
      });
    });

    describe('WHEN extracting different value types', () => {
      it('THEN should handle string values', () => {
        // GIVEN
        const obj = {
          name: 'Test Workspace',
          name_doc: 'The workspace name',
        };

        // WHEN
        const result = DocValUtil.extract<string>(obj, 'name');

        // THEN
        expect(result.val).toBe('Test Workspace');
        expect(result.doc).toBe('The workspace name');
      });

      it('THEN should handle number values', () => {
        // GIVEN
        const obj = {
          version: 42,
          version_doc: 'Configuration version',
        };

        // WHEN
        const result = DocValUtil.extract<number>(obj, 'version');

        // THEN
        expect(result.val).toBe(42);
        expect(result.doc).toBe('Configuration version');
      });

      it('THEN should handle boolean values', () => {
        // GIVEN
        const obj = {
          enabled: true,
          enabled_doc: 'Whether feature is enabled',
        };

        // WHEN
        const result = DocValUtil.extract<boolean>(obj, 'enabled');

        // THEN
        expect(result.val).toBe(true);
        expect(result.doc).toBe('Whether feature is enabled');
      });

      it('THEN should handle array values', () => {
        // GIVEN
        const obj = {
          tags: ['tag1', 'tag2'],
          tags_doc: 'List of tags',
        };

        // WHEN
        const result = DocValUtil.extract<string[]>(obj, 'tags');

        // THEN
        expect(result.val).toEqual(['tag1', 'tag2']);
        expect(result.doc).toBe('List of tags');
      });
    });
  });

  describe('GIVEN an object missing the value field', () => {
    describe('WHEN extracting a DocVal', () => {
      it('THEN should throw error with field name', () => {
        // GIVEN
        const obj = {
          vaults_doc: 'Map of vault paths',
        };

        // WHEN & THEN
        expect(() => DocValUtil.extract(obj, 'vaults')).toThrow(
          'Missing required field [vaults] in JSON object.'
        );
      });
    });
  });

  describe('GIVEN an object missing the _doc field', () => {
    describe('WHEN extracting a DocVal', () => {
      it('THEN should throw error with doc field name', () => {
        // GIVEN
        const obj = {
          vaults: {},
        };

        // WHEN & THEN
        expect(() => DocValUtil.extract(obj, 'vaults')).toThrow(
          'Missing required documentation field [vaults_doc] in JSON object.'
        );
      });
    });
  });

  describe('GIVEN an object where _doc field is not a string', () => {
    describe('WHEN extracting a DocVal', () => {
      it('THEN should throw error for number doc', () => {
        // GIVEN
        const obj = {
          vaults: {},
          vaults_doc: 123,
        };

        // WHEN & THEN
        expect(() => DocValUtil.extract(obj, 'vaults')).toThrow(
          'Documentation field [vaults_doc] must be a string, but got [number].'
        );
      });

      it('THEN should throw error for boolean doc', () => {
        // GIVEN
        const obj = {
          enabled: true,
          enabled_doc: true,
        };

        // WHEN & THEN
        expect(() => DocValUtil.extract(obj, 'enabled')).toThrow(
          'Documentation field [enabled_doc] must be a string, but got [boolean].'
        );
      });

      it('THEN should throw error for object doc', () => {
        // GIVEN
        const obj = {
          config: {},
          config_doc: { nested: 'doc' },
        };

        // WHEN & THEN
        expect(() => DocValUtil.extract(obj, 'config')).toThrow(
          'Documentation field [config_doc] must be a string, but got [object].'
        );
      });
    });
  });

  describe('GIVEN a DocVal', () => {
    describe('WHEN converting to object', () => {
      it('THEN should create object with field and _doc field', () => {
        // GIVEN
        const docVal = {
          val: { 'notes': {}, 'work': {} },
          doc: 'Map of vault paths',
        };

        // WHEN
        const result = DocValUtil.toObject('vaults', docVal);

        // THEN
        expect(result).toEqual({
          vaults: { 'notes': {}, 'work': {} },
          vaults_doc: 'Map of vault paths',
        });
      });

      it('THEN should handle different field names', () => {
        // GIVEN
        const docVal = {
          val: 'test value',
          doc: 'test documentation',
        };

        // WHEN
        const result = DocValUtil.toObject('customField', docVal);

        // THEN
        expect(result).toEqual({
          customField: 'test value',
          customField_doc: 'test documentation',
        });
      });
    });
  });

  describe('GIVEN a value and documentation string', () => {
    describe('WHEN creating a DocVal', () => {
      it('THEN should wrap them in DocVal structure', () => {
        // GIVEN
        const val = { 'notes': {} };
        const doc = 'Vault configuration';

        // WHEN
        const result = DocValUtil.create(val, doc);

        // THEN
        expect(result.val).toEqual({ 'notes': {} });
        expect(result.doc).toBe('Vault configuration');
      });

      it('THEN should handle primitive values', () => {
        // GIVEN & WHEN
        const stringDocVal = DocValUtil.create('test', 'string value');
        const numberDocVal = DocValUtil.create(42, 'number value');
        const boolDocVal = DocValUtil.create(true, 'bool value');

        // THEN
        expect(stringDocVal).toEqual({ val: 'test', doc: 'string value' });
        expect(numberDocVal).toEqual({ val: 42, doc: 'number value' });
        expect(boolDocVal).toEqual({ val: true, doc: 'bool value' });
      });
    });
  });

  describe('GIVEN DocValUtil roundtrip', () => {
    describe('WHEN creating, converting to object, and extracting', () => {
      it('THEN should preserve original value and doc', () => {
        // GIVEN
        const originalVal = { nested: { deep: 'value' } };
        const originalDoc = 'Complex nested structure';

        // WHEN
        const docVal = DocValUtil.create(originalVal, originalDoc);
        const obj = DocValUtil.toObject('config', docVal);
        const extracted = DocValUtil.extract<typeof originalVal>(obj, 'config');

        // THEN
        expect(extracted.val).toEqual(originalVal);
        expect(extracted.doc).toBe(originalDoc);
      });
    });
  });
});
