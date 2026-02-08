import { describe, it, expect } from 'vitest';
import { ReadInLogLineUtil } from './ReadInLogLineUtil';
import { ReadInLogLine } from './ReadInLogLine';
import { ReadInVal } from './ReadInVal';
import { DocNoteIdV2, NoOpOutFactory } from '@thorg/core-shared';
import { EpochMillis } from '../../data/EpochMillis';

describe('ReadInLogLineUtil', () => {
  const out = NoOpOutFactory.INSTANCE.getOutForClass('ReadInLogLineUtil.test');

  // Helper to create test log line
  const createLogLine = (values?: ReadInVal[]): ReadInLogLine => ({
    timestamp: EpochMillis.parseIso8601('2025-11-20T10:00:00.000Z')!,
    clazz: 'TestClass',
    level: 'info',
    message: 'Test message',
    origin: 'test',
    sequenceNum: 1,
    ...(values !== undefined ? { values } : {}),
  });

  describe('Basic functionality', () => {
    it('GIVEN log line with undefined values THEN should return empty array', () => {
      // GIVEN
      const logLine = createLogLine(); // No values field

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN log line with empty values array THEN should return empty array', () => {
      // GIVEN
      const logLine = createLogLine([]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN single value with no nesting THEN should return that value', () => {
      // GIVEN
      const val: ReadInVal = {
        value: 'test',
        type: 'NOTE',
      };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toBe(val);
    });

    it('GIVEN multiple values with no nesting THEN should return all values', () => {
      // GIVEN
      const val1: ReadInVal = { value: 'test1', type: 'NOTE' };
      const val2: ReadInVal = { value: 'test2', type: 'NOTE' };
      const val3: ReadInVal = { value: 42, type: 'COUNT' };
      const logLine = createLogLine([val1, val2, val3]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(3);
      expect(result).toEqual([val1, val2, val3]);
    });
  });

  describe('Nested values', () => {
    it('GIVEN nested values (one level) THEN should collect all recursively', () => {
      // GIVEN
      const nestedVal1: ReadInVal = { value: 'detail1', type: 'NOTE' };
      const nestedVal2: ReadInVal = { value: 'detail2', type: 'NOTE' };

      const parentVal: ReadInVal = {
        value: {
          message: 'Error occurred',
          values: [nestedVal1, nestedVal2],
        },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([parentVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(3); // Parent + 2 nested
      expect(result[0]).toBe(parentVal); // Parent first
      expect(result[1]).toBe(nestedVal1); // Child 1
      expect(result[2]).toBe(nestedVal2); // Child 2
    });

    it('GIVEN deep nesting (3 levels) THEN should collect all recursively', () => {
      // GIVEN
      const leafVal: ReadInVal = { value: 'leaf', type: 'NOTE' };

      const level2Val: ReadInVal = {
        value: {
          values: [leafVal],
        },
        type: 'LEVEL2',
      };

      const level1Val: ReadInVal = {
        value: {
          values: [level2Val],
        },
        type: 'LEVEL1',
      };

      const rootVal: ReadInVal = {
        value: {
          values: [level1Val],
        },
        type: 'ROOT',
      };

      const logLine = createLogLine([rootVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(4);
      expect(result[0]).toBe(rootVal); // Depth 0
      expect(result[1]).toBe(level1Val); // Depth 1
      expect(result[2]).toBe(level2Val); // Depth 2
      expect(result[3]).toBe(leafVal); // Depth 3
    });

    it('GIVEN mix of nested and non-nested values THEN should collect correctly', () => {
      // GIVEN
      const simpleVal: ReadInVal = { value: 'simple', type: 'NOTE' };

      const nestedChild: ReadInVal = { value: 'nested', type: 'NOTE' };
      const nestedParent: ReadInVal = {
        value: { values: [nestedChild] },
        type: 'THROWABLE',
      };

      const anotherSimple: ReadInVal = { value: 42, type: 'COUNT' };

      const logLine = createLogLine([simpleVal, nestedParent, anotherSimple]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(4);
      expect(result[0]).toBe(simpleVal);
      expect(result[1]).toBe(nestedParent);
      expect(result[2]).toBe(nestedChild);
      expect(result[3]).toBe(anotherSimple);
    });
  });

  describe('Error handling', () => {
    it('GIVEN invalid nested value (missing type) THEN should skip and continue', () => {
      // GIVEN
      const invalidNested = { value: 'no-type-field' }; // Missing type
      const validNested: ReadInVal = { value: 'valid', type: 'NOTE' };

      const parentVal: ReadInVal = {
        value: {
          values: [invalidNested, validNested],
        },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([parentVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(2); // Parent + 1 valid nested (invalid skipped)
      expect(result[0]).toBe(parentVal);
      expect(result[1]).toBe(validNested);
    });

    it('GIVEN invalid nested value (type not string) THEN should skip and continue', () => {
      // GIVEN
      const invalidNested = { value: 'test', type: 123 }; // type is number
      const validNested: ReadInVal = { value: 'valid', type: 'NOTE' };

      const parentVal: ReadInVal = {
        value: {
          values: [validNested, invalidNested],
        },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([parentVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0]).toBe(parentVal);
      expect(result[1]).toBe(validNested);
    });

    it('GIVEN multiple invalid nested values THEN should skip all invalid', () => {
      // GIVEN
      const invalid1 = { value: 'test' }; // Missing type
      const valid1: ReadInVal = { value: 'v1', type: 'NOTE' };
      const invalid2 = { type: 'NOTE' }; // Missing value
      const valid2: ReadInVal = { value: 'v2', type: 'NOTE' };

      const parentVal: ReadInVal = {
        value: {
          values: [invalid1, valid1, invalid2, valid2],
        },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([parentVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(3); // Parent + 2 valid
      expect(result).toEqual([parentVal, valid1, valid2]);
    });
  });

  describe('Edge cases', () => {
    it('GIVEN value is number THEN should include value without recursion', () => {
      // GIVEN
      const val: ReadInVal = { value: 42, type: 'COUNT' };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toBe(val);
    });

    it('GIVEN value is string THEN should include value without recursion', () => {
      // GIVEN
      const val: ReadInVal = { value: 'test string', type: 'NOTE' };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toBe(val);
    });

    it('GIVEN value is null THEN should include value without recursion', () => {
      // GIVEN
      const val: ReadInVal = { value: null, type: 'UNDEFINED_TYPE' };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toBe(val);
    });

    it('GIVEN value object has no values property THEN should include without recursion', () => {
      // GIVEN
      const val: ReadInVal = {
        value: { path: '/test/path' },
        type: 'FILE_PATH',
      };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toBe(val);
    });

    it('GIVEN values property is not array THEN should include parent only', () => {
      // GIVEN
      const val: ReadInVal = {
        value: {
          values: 'should-be-array', // String instead of array
        },
        type: 'THROWABLE',
      };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toBe(val);
    });

    it('GIVEN values array is empty THEN should include parent only', () => {
      // GIVEN
      const val: ReadInVal = {
        value: {
          values: [], // Empty array
        },
        type: 'THROWABLE',
      };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toBe(val);
    });

    it('GIVEN value is boolean THEN should include value without recursion', () => {
      // GIVEN
      const val: ReadInVal = { value: true, type: 'BOOLEAN' };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toBe(val);
    });

    it('GIVEN value is array (not object) THEN should include value without recursion', () => {
      // GIVEN
      const val: ReadInVal = { value: [1, 2, 3], type: 'ARRAY' };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toBe(val);
    });
  });

  describe('Order verification', () => {
    it('GIVEN nested structure THEN should return pre-order (parent before children)', () => {
      // GIVEN
      const child1: ReadInVal = { value: 'c1', type: 'NOTE' };
      const child2: ReadInVal = { value: 'c2', type: 'NOTE' };

      const parent: ReadInVal = {
        value: { values: [child1, child2] },
        type: 'PARENT',
      };

      const logLine = createLogLine([parent]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      // Parent should come before children
      expect(result[0]).toBe(parent);
      expect(result[1]).toBe(child1);
      expect(result[2]).toBe(child2);
    });

    it('GIVEN multiple siblings THEN should preserve order', () => {
      // GIVEN
      const val1: ReadInVal = { value: 'first', type: 'NOTE' };
      const val2: ReadInVal = { value: 'second', type: 'NOTE' };
      const val3: ReadInVal = { value: 'third', type: 'NOTE' };

      const logLine = createLogLine([val1, val2, val3]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result[0]).toBe(val1);
      expect(result[1]).toBe(val2);
      expect(result[2]).toBe(val3);
    });

    it('GIVEN complex nested structure THEN should maintain depth-first pre-order', () => {
      // GIVEN
      const leaf1: ReadInVal = { value: 'leaf1', type: 'NOTE' };
      const leaf2: ReadInVal = { value: 'leaf2', type: 'NOTE' };

      const branch1: ReadInVal = {
        value: { values: [leaf1, leaf2] },
        type: 'BRANCH1',
      };

      const leaf3: ReadInVal = { value: 'leaf3', type: 'NOTE' };

      const branch2: ReadInVal = {
        value: { values: [leaf3] },
        type: 'BRANCH2',
      };

      const root: ReadInVal = {
        value: { values: [branch1, branch2] },
        type: 'ROOT',
      };

      const logLine = createLogLine([root]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      // Expected order: root, branch1, leaf1, leaf2, branch2, leaf3
      expect(result).toHaveLength(6);
      expect(result[0]).toBe(root);
      expect(result[1]).toBe(branch1);
      expect(result[2]).toBe(leaf1);
      expect(result[3]).toBe(leaf2);
      expect(result[4]).toBe(branch2);
      expect(result[5]).toBe(leaf3);
    });
  });

  describe('Real-world example', () => {
    it('GIVEN THROWABLE with nested details THEN should collect all (real-world example)', () => {
      // GIVEN - Simulates the example from task description:
      // Top level THROWABLE with 3 nested values = 4 total
      const detail1: ReadInVal = { value: 'stack trace line 1', type: 'NOTE' };
      const detail2: ReadInVal = { value: 'stack trace line 2', type: 'NOTE' };
      const detail3: ReadInVal = { value: 'error code', type: 'NOTE' };

      const throwableVal: ReadInVal = {
        value: {
          message: 'NullPointerException',
          stackTrace: '...',
          values: [detail1, detail2, detail3],
        },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(4); // 1 THROWABLE + 3 nested
      expect(result[0].type).toBe('THROWABLE');
      expect(result[1]).toBe(detail1);
      expect(result[2]).toBe(detail2);
      expect(result[3]).toBe(detail3);
    });

    it('GIVEN log line with multiple top-level values including nested THEN should collect all', () => {
      // GIVEN
      const simpleNote: ReadInVal = { value: 'Simple note', type: 'NOTE' };

      const nestedDetail: ReadInVal = { value: 'Nested detail', type: 'NOTE' };
      const throwable: ReadInVal = {
        value: {
          message: 'Error',
          values: [nestedDetail],
        },
        type: 'THROWABLE',
      };

      const count: ReadInVal = { value: 42, type: 'COUNT' };

      const logLine = createLogLine([simpleNote, throwable, count]);

      // WHEN
      const result = ReadInLogLineUtil.collectAllValues(logLine, out);

      // THEN
      expect(result).toHaveLength(4);
      expect(result[0]).toBe(simpleNote);
      expect(result[1]).toBe(throwable);
      expect(result[2]).toBe(nestedDetail);
      expect(result[3]).toBe(count);
    });
  });
});

describe('collectDocNoteIds', () => {
  const out = NoOpOutFactory.INSTANCE.getOutForClass('ReadInLogLineUtil.test');

  // Helper to create test log line
  const createLogLine = (values?: ReadInVal[]): ReadInLogLine => ({
    timestamp: EpochMillis.parseIso8601('2025-11-20T10:00:00.000Z')!,
    clazz: 'TestClass',
    level: 'info',
    message: 'Test message',
    origin: 'test',
    sequenceNum: 1,
    ...(values !== undefined ? { values } : {}),
  });

  // Helper to create DocNoteIdV2
  const createDocNoteId = (noteId: string, title: string): DocNoteIdV2 => ({
    noteId,
    conciseTitle: title,
  });

  describe('Basic functionality', () => {
    it('GIVEN log line with no values THEN should return empty array', () => {
      // GIVEN
      const logLine = createLogLine(); // No values field

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN log line with empty values array THEN should return empty array', () => {
      // GIVEN
      const logLine = createLogLine([]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN no CLIENT_DOC_NOTE_ID values THEN should return empty array', () => {
      // GIVEN
      const val1: ReadInVal = { value: 'test', type: 'NOTE' };
      const val2: ReadInVal = { value: 42, type: 'COUNT' };
      const logLine = createLogLine([val1, val2]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN single CLIENT_DOC_NOTE_ID THEN should return that doc note', () => {
      // GIVEN
      const docNote = createDocNoteId('abc123', 'Test Doc');
      const val: ReadInVal = {
        value: docNote,
        type: 'CLIENT_DOC_NOTE_ID',
      };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual(docNote);
    });

    it('GIVEN multiple CLIENT_DOC_NOTE_IDs THEN should return all', () => {
      // GIVEN
      const doc1 = createDocNoteId('abc', 'Doc 1');
      const doc2 = createDocNoteId('def', 'Doc 2');
      const doc3 = createDocNoteId('ghi', 'Doc 3');

      const val1: ReadInVal = { value: doc1, type: 'CLIENT_DOC_NOTE_ID' };
      const val2: ReadInVal = { value: doc2, type: 'CLIENT_DOC_NOTE_ID' };
      const val3: ReadInVal = { value: doc3, type: 'CLIENT_DOC_NOTE_ID' };

      const logLine = createLogLine([val1, val2, val3]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(3);
      expect(result).toEqual([doc1, doc2, doc3]);
    });

    it('GIVEN mix of CLIENT_DOC_NOTE_ID and other types THEN should filter correctly', () => {
      // GIVEN
      const docNote = createDocNoteId('xyz', 'Important Doc');
      const noteVal: ReadInVal = { value: 'some text', type: 'NOTE' };
      const docVal: ReadInVal = { value: docNote, type: 'CLIENT_DOC_NOTE_ID' };
      const countVal: ReadInVal = { value: 42, type: 'COUNT' };

      const logLine = createLogLine([noteVal, docVal, countVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual(docNote);
    });

    it('GIVEN single SERVER_DOC_NOTE_ID THEN should return that doc note', () => {
      // GIVEN
      const docNote = createDocNoteId('server123', 'Server Doc');
      const val: ReadInVal = {
        value: docNote,
        type: 'SERVER_DOC_NOTE_ID',
      };
      const logLine = createLogLine([val]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual(docNote);
    });

    it('GIVEN mix of CLIENT_DOC_NOTE_ID and SERVER_DOC_NOTE_ID THEN should return both', () => {
      // GIVEN
      const clientDoc = createDocNoteId('client1', 'Client Doc');
      const serverDoc = createDocNoteId('server1', 'Server Doc');

      const clientVal: ReadInVal = { value: clientDoc, type: 'CLIENT_DOC_NOTE_ID' };
      const serverVal: ReadInVal = { value: serverDoc, type: 'SERVER_DOC_NOTE_ID' };

      const logLine = createLogLine([clientVal, serverVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result).toEqual([clientDoc, serverDoc]);
    });
  });

  describe('Nested values', () => {
    it('GIVEN nested CLIENT_DOC_NOTE_ID in THROWABLE THEN should extract correctly', () => {
      // GIVEN
      const docNote = createDocNoteId('nested123', 'Nested Doc');
      const nestedDocVal: ReadInVal = {
        value: docNote,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const throwableVal: ReadInVal = {
        value: {
          message: 'Error occurred',
          values: [nestedDocVal],
        },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual(docNote);
    });

    it('GIVEN deeply nested CLIENT_DOC_NOTE_IDs THEN should extract all', () => {
      // GIVEN
      const doc1 = createDocNoteId('deep1', 'Deep Doc 1');
      const doc2 = createDocNoteId('deep2', 'Deep Doc 2');

      const deepestVal: ReadInVal = {
        value: doc2,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const level2: ReadInVal = {
        value: { values: [deepestVal] },
        type: 'LEVEL2',
      };

      const level1Val: ReadInVal = {
        value: doc1,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const rootVal: ReadInVal = {
        value: { values: [level1Val, level2] },
        type: 'ROOT',
      };

      const logLine = createLogLine([rootVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0]).toEqual(doc1);
      expect(result[1]).toEqual(doc2);
    });

    it('GIVEN mix of nested and top-level doc notes THEN should collect all', () => {
      // GIVEN
      const topDoc = createDocNoteId('top', 'Top Level');
      const nestedDoc = createDocNoteId('nested', 'Nested Level');

      const topVal: ReadInVal = {
        value: topDoc,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const nestedVal: ReadInVal = {
        value: nestedDoc,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const throwable: ReadInVal = {
        value: { values: [nestedVal] },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([topVal, throwable]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0]).toEqual(topDoc);
      expect(result[1]).toEqual(nestedDoc);
    });

    it('GIVEN nested SERVER_DOC_NOTE_ID in THROWABLE THEN should extract correctly', () => {
      // GIVEN
      const docNote = createDocNoteId('serverNested', 'Server Nested Doc');
      const nestedDocVal: ReadInVal = {
        value: docNote,
        type: 'SERVER_DOC_NOTE_ID',
      };

      const throwableVal: ReadInVal = {
        value: {
          message: 'Server error occurred',
          values: [nestedDocVal],
        },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual(docNote);
    });

    it('GIVEN nested mix of CLIENT and SERVER doc note IDs THEN should collect all', () => {
      // GIVEN
      const clientDoc = createDocNoteId('client', 'Client Doc');
      const serverDoc = createDocNoteId('server', 'Server Doc');

      const clientVal: ReadInVal = {
        value: clientDoc,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const serverVal: ReadInVal = {
        value: serverDoc,
        type: 'SERVER_DOC_NOTE_ID',
      };

      const throwable: ReadInVal = {
        value: { values: [clientVal, serverVal] },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([throwable]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0]).toEqual(clientDoc);
      expect(result[1]).toEqual(serverDoc);
    });
  });

  describe('Deduplication', () => {
    it('GIVEN duplicate noteIds (same noteId) THEN should deduplicate', () => {
      // GIVEN - Two doc notes with same noteId but different titles
      const doc1 = createDocNoteId('duplicate', 'Title 1');
      const doc2 = createDocNoteId('duplicate', 'Title 2');

      const val1: ReadInVal = { value: doc1, type: 'CLIENT_DOC_NOTE_ID' };
      const val2: ReadInVal = { value: doc2, type: 'CLIENT_DOC_NOTE_ID' };

      const logLine = createLogLine([val1, val2]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN - Should only return first occurrence
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual(doc1); // First occurrence preserved
    });

    it('GIVEN duplicate in nested structure THEN should deduplicate', () => {
      // GIVEN
      const doc = createDocNoteId('dup', 'Duplicate Doc');

      const topVal: ReadInVal = { value: doc, type: 'CLIENT_DOC_NOTE_ID' };
      const nestedVal: ReadInVal = { value: doc, type: 'CLIENT_DOC_NOTE_ID' };

      const throwable: ReadInVal = {
        value: { values: [nestedVal] },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([topVal, throwable]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual(doc);
    });

    it('GIVEN multiple duplicates and unique THEN should handle correctly', () => {
      // GIVEN
      const doc1 = createDocNoteId('id1', 'Doc 1');
      const doc2 = createDocNoteId('id2', 'Doc 2');
      const doc1Dup = createDocNoteId('id1', 'Doc 1 Duplicate');

      const val1: ReadInVal = { value: doc1, type: 'CLIENT_DOC_NOTE_ID' };
      const val2: ReadInVal = { value: doc2, type: 'CLIENT_DOC_NOTE_ID' };
      const val3: ReadInVal = { value: doc1Dup, type: 'CLIENT_DOC_NOTE_ID' };

      const logLine = createLogLine([val1, val2, val3]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0]).toEqual(doc1); // First id1
      expect(result[1]).toEqual(doc2);
    });
  });

  describe('Error handling', () => {
    it('GIVEN invalid DocNoteIdV2 (missing noteId) THEN should skip and continue', () => {
      // GIVEN
      const invalidDoc = { conciseTitle: 'Title only' }; // Missing noteId
      const validDoc = createDocNoteId('valid', 'Valid Doc');

      const invalidVal: ReadInVal = {
        value: invalidDoc,
        type: 'CLIENT_DOC_NOTE_ID',
      };
      const validVal: ReadInVal = {
        value: validDoc,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const logLine = createLogLine([invalidVal, validVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN - Should skip invalid, return valid
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual(validDoc);
    });

    it('GIVEN invalid DocNoteIdV2 (missing conciseTitle) THEN should skip', () => {
      // GIVEN
      const invalidDoc = { noteId: 'abc' }; // Missing conciseTitle
      const invalidVal: ReadInVal = {
        value: invalidDoc,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const logLine = createLogLine([invalidVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN CLIENT_DOC_NOTE_ID with primitive value THEN should skip', () => {
      // GIVEN
      const invalidVal: ReadInVal = {
        value: 'not an object',
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const logLine = createLogLine([invalidVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN CLIENT_DOC_NOTE_ID with null value THEN should skip', () => {
      // GIVEN
      const invalidVal: ReadInVal = {
        value: null,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const logLine = createLogLine([invalidVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN mix of valid and invalid CLIENT_DOC_NOTE_IDs THEN should collect only valid', () => {
      // GIVEN
      const valid1 = createDocNoteId('v1', 'Valid 1');
      const valid2 = createDocNoteId('v2', 'Valid 2');

      const val1: ReadInVal = { value: valid1, type: 'CLIENT_DOC_NOTE_ID' };
      const invalid1: ReadInVal = { value: 'string', type: 'CLIENT_DOC_NOTE_ID' };
      const val2: ReadInVal = { value: valid2, type: 'CLIENT_DOC_NOTE_ID' };
      const invalid2: ReadInVal = { value: { noteId: 'only' }, type: 'CLIENT_DOC_NOTE_ID' };

      const logLine = createLogLine([val1, invalid1, val2, invalid2]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0]).toEqual(valid1);
      expect(result[1]).toEqual(valid2);
    });
  });

  describe('Real-world scenarios', () => {
    it('GIVEN error with multiple doc note references THEN should extract all', () => {
      // GIVEN - Simulates real error with config-related doc notes
      const serverPortDoc = createDocNoteId('7ml5vti6lmwp7uduze2k51f', 'Server port');
      const javaPathDoc = createDocNoteId('qpv82ki9dujubuqmr35xv49', 'Java Executable Path');

      const errorDetails: ReadInVal = {
        value: serverPortDoc,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const additionalInfo: ReadInVal = {
        value: javaPathDoc,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const throwableVal: ReadInVal = {
        value: {
          message: 'Failed to start server',
          stackTrace: '...',
          values: [errorDetails, additionalInfo],
        },
        type: 'THROWABLE',
      };

      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0].noteId).toBe('7ml5vti6lmwp7uduze2k51f');
      expect(result[1].noteId).toBe('qpv82ki9dujubuqmr35xv49');
    });

    it('GIVEN complex nested error with mixed content THEN should extract doc notes', () => {
      // GIVEN
      const configDoc = createDocNoteId('config123', 'Configuration Guide');

      const note1: ReadInVal = { value: 'Error context', type: 'NOTE' };
      const docVal: ReadInVal = { value: configDoc, type: 'CLIENT_DOC_NOTE_ID' };
      const count: ReadInVal = { value: 3, type: 'COUNT' };

      const nestedError: ReadInVal = {
        value: { values: [note1, docVal, count] },
        type: 'NESTED_ERROR',
      };

      const topNote: ReadInVal = { value: 'Top level info', type: 'NOTE' };

      const logLine = createLogLine([topNote, nestedError]);

      // WHEN
      const result = ReadInLogLineUtil.collectDocNoteIds(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual(configDoc);
    });
  });
});

describe('collectExceptionInfo', () => {
  const out = NoOpOutFactory.INSTANCE.getOutForClass('ReadInLogLineUtil.test');

  // Helper to create test log line
  const createLogLine = (values?: ReadInVal[]): ReadInLogLine => ({
    timestamp: EpochMillis.parseIso8601('2025-11-20T10:00:00.000Z')!,
    clazz: 'TestClass',
    level: 'info',
    message: 'Test message',
    origin: 'test',
    sequenceNum: 1,
    ...(values !== undefined ? { values } : {}),
  });

  describe('Basic functionality', () => {
    it('GIVEN log line with no values THEN should return empty array', () => {
      // GIVEN
      const logLine = createLogLine(); // No values field

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN log line with empty values array THEN should return empty array', () => {
      // GIVEN
      const logLine = createLogLine([]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN no ERROR_TS or THROWABLE_KT values THEN should return empty array', () => {
      // GIVEN
      const val1: ReadInVal = { value: 'test', type: 'NOTE' };
      const val2: ReadInVal = { value: 42, type: 'COUNT' };
      const logLine = createLogLine([val1, val2]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN single ERROR_TS value THEN should extract exception message', () => {
      // GIVEN
      const errorVal: ReadInVal = {
        value: {
          name: 'TypeError',
          message: 'Cannot read property of undefined',
          stack: 'TypeError: Cannot read property\\n  at file.ts:10',
        },
        type: 'ERROR_TS',
      };
      const logLine = createLogLine([errorVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].message).toBe('Cannot read property of undefined');
    });

    it('GIVEN single THROWABLE_KT value THEN should extract exception message', () => {
      // GIVEN
      const throwableVal: ReadInVal = {
        value: {
          name: 'ThorgBaseError',
          message: 'Failed to initialize server',
          values: [],
          stack: 'ThorgBaseError: Failed\\n  at Server.kt:42',
        },
        type: 'THROWABLE_KT',
      };
      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].message).toBe('Failed to initialize server');
    });

    it('GIVEN multiple exception values THEN should extract all messages', () => {
      // GIVEN
      const error1: ReadInVal = {
        value: { name: 'Error', message: 'First error' },
        type: 'ERROR_TS',
      };
      const error2: ReadInVal = {
        value: { name: 'ThorgError', message: 'Second error' },
        type: 'THROWABLE_KT',
      };

      const logLine = createLogLine([error1, error2]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0].message).toBe('First error');
      expect(result[1].message).toBe('Second error');
    });

    it('GIVEN mix of exception and other values THEN should filter correctly', () => {
      // GIVEN
      const noteVal: ReadInVal = { value: 'some text', type: 'NOTE' };
      const errorVal: ReadInVal = {
        value: { message: 'Error occurred' },
        type: 'ERROR_TS',
      };
      const countVal: ReadInVal = { value: 42, type: 'COUNT' };

      const logLine = createLogLine([noteVal, errorVal, countVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].message).toBe('Error occurred');
    });
  });

  describe('Nested values', () => {
    it('GIVEN nested ERROR_TS in parent value THEN should extract correctly', () => {
      // GIVEN
      const nestedError: ReadInVal = {
        value: { message: 'Nested error message' },
        type: 'ERROR_TS',
      };

      const parentVal: ReadInVal = {
        value: {
          details: 'Some details',
          values: [nestedError],
        },
        type: 'PARENT',
      };

      const logLine = createLogLine([parentVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].message).toBe('Nested error message');
    });

    it('GIVEN nested THROWABLE_KT in multiple levels THEN should extract all', () => {
      // GIVEN
      const deepError: ReadInVal = {
        value: { message: 'Deep error' },
        type: 'THROWABLE_KT',
      };

      const level2: ReadInVal = {
        value: { values: [deepError] },
        type: 'LEVEL2',
      };

      const level1: ReadInVal = {
        value: { values: [level2] },
        type: 'LEVEL1',
      };

      const logLine = createLogLine([level1]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].message).toBe('Deep error');
    });

    it('GIVEN mix of nested and top-level exceptions THEN should collect all', () => {
      // GIVEN
      const topError: ReadInVal = {
        value: { message: 'Top level error' },
        type: 'ERROR_TS',
      };

      const nestedError: ReadInVal = {
        value: { message: 'Nested error' },
        type: 'THROWABLE_KT',
      };

      const parent: ReadInVal = {
        value: { values: [nestedError] },
        type: 'PARENT',
      };

      const logLine = createLogLine([topError, parent]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0].message).toBe('Top level error');
      expect(result[1].message).toBe('Nested error');
    });
  });

  describe('Error handling', () => {
    it('GIVEN ERROR_TS with missing message field THEN should skip and continue', () => {
      // GIVEN
      const invalidError: ReadInVal = {
        value: { name: 'Error', stack: 'stack trace' }, // Missing message
        type: 'ERROR_TS',
      };
      const validError: ReadInVal = {
        value: { message: 'Valid error' },
        type: 'ERROR_TS',
      };

      const logLine = createLogLine([invalidError, validError]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN - Should skip invalid, return valid
      expect(result).toHaveLength(1);
      expect(result[0].message).toBe('Valid error');
    });

    it('GIVEN ERROR_TS with non-string message THEN should skip', () => {
      // GIVEN
      const invalidError: ReadInVal = {
        value: { message: 123 }, // message is number
        type: 'ERROR_TS',
      };

      const logLine = createLogLine([invalidError]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN ERROR_TS with primitive value THEN should skip', () => {
      // GIVEN
      const invalidError: ReadInVal = {
        value: 'not an object',
        type: 'ERROR_TS',
      };

      const logLine = createLogLine([invalidError]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN ERROR_TS with null value THEN should skip', () => {
      // GIVEN
      const invalidError: ReadInVal = {
        value: null,
        type: 'ERROR_TS',
      };

      const logLine = createLogLine([invalidError]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN mix of valid and invalid exceptions THEN should collect only valid', () => {
      // GIVEN
      const valid1: ReadInVal = {
        value: { message: 'Error 1' },
        type: 'ERROR_TS',
      };
      const invalid1: ReadInVal = {
        value: 'string',
        type: 'THROWABLE_KT',
      };
      const valid2: ReadInVal = {
        value: { message: 'Error 2' },
        type: 'THROWABLE_KT',
      };
      const invalid2: ReadInVal = {
        value: { name: 'NoMessage' },
        type: 'ERROR_TS',
      };

      const logLine = createLogLine([valid1, invalid1, valid2, invalid2]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0].message).toBe('Error 1');
      expect(result[1].message).toBe('Error 2');
    });
  });

  describe('Real-world scenarios', () => {
    it('GIVEN error from ValError serialization THEN should extract message', () => {
      // GIVEN - Simulates ValError.toJson() output
      const errorVal: ReadInVal = {
        value: {
          name: 'CustomError',
          message: 'Test message',
          stack: 'Error: Test message\\n  at func1 (file.ts:10)\\n  at func2 (file.ts:20)',
        },
        type: 'ERROR_TS',
      };

      const logLine = createLogLine([errorVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].message).toBe('Test message');
    });

    it('GIVEN error from ThorgBaseError.toJSON() THEN should extract message', () => {
      // GIVEN - Simulates ThorgBaseError.toJSON() output
      const throwableVal: ReadInVal = {
        value: {
          name: 'ThorgBaseError',
          message: 'Server initialization failed',
          values: [],
          cause: {
            kind: 'Error',
            message: 'Port already in use',
          },
          stack: 'ThorgBaseError: Server initialization failed\\n  at Server.ts:42',
        },
        type: 'THROWABLE_KT',
      };

      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].message).toBe('Server initialization failed');
    });

    it('GIVEN complex error with nested exceptions in values THEN should extract top-level message', () => {
      // GIVEN
      const nestedError: ReadInVal = {
        value: { message: 'Cause error' },
        type: 'ERROR_TS',
      };

      const mainError: ReadInVal = {
        value: {
          message: 'Main error occurred',
          values: [nestedError],
        },
        type: 'THROWABLE_KT',
      };

      const logLine = createLogLine([mainError]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(2);
      expect(result[0].message).toBe('Main error occurred');
      expect(result[1].message).toBe('Cause error');
    });
  });

  describe('Cause chain extraction', () => {
    it('GIVEN THROWABLE_KT with simple class name THEN should extract simple name', () => {
      // GIVEN
      const throwableVal: ReadInVal = {
        value: {
          class: 'io.micronaut.context.exceptions.BeanInstantiationException',
          message: 'Bean instantiation failed',
          values: [],
        },
        type: 'THROWABLE_KT',
      };
      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].simpleClassName).toBe('BeanInstantiationException');
      expect(result[0].message).toBe('Bean instantiation failed');
    });

    it('GIVEN THROWABLE_KT with single cause THEN should extract both', () => {
      // GIVEN
      const throwableVal: ReadInVal = {
        value: {
          class: 'com.example.OuterException',
          message: 'Outer error occurred',
          values: [],
          cause: {
            class: 'com.example.InnerException',
            message: 'Inner root cause',
            values: [],
          },
        },
        type: 'THROWABLE_KT',
      };
      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].simpleClassName).toBe('OuterException');
      expect(result[0].message).toBe('Outer error occurred');
      expect(result[0].cause).toBeDefined();
      expect(result[0].cause!.simpleClassName).toBe('InnerException');
      expect(result[0].cause!.message).toBe('Inner root cause');
      expect(result[0].cause!.cause).toBeUndefined();
    });

    it('GIVEN THROWABLE_KT with multiple nested causes THEN should extract full chain', () => {
      // GIVEN
      const throwableVal: ReadInVal = {
        value: {
          class: 'com.example.Level1Exception',
          message: 'Level 1 error',
          values: [],
          cause: {
            class: 'com.example.Level2Exception',
            message: 'Level 2 error',
            values: [],
            cause: {
              class: 'com.example.Level3Exception',
              message: 'Level 3 root cause',
              values: [],
            },
          },
        },
        type: 'THROWABLE_KT',
      };
      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].simpleClassName).toBe('Level1Exception');
      expect(result[0].message).toBe('Level 1 error');
      expect(result[0].cause).toBeDefined();
      expect(result[0].cause!.simpleClassName).toBe('Level2Exception');
      expect(result[0].cause!.message).toBe('Level 2 error');
      expect(result[0].cause!.cause).toBeDefined();
      expect(result[0].cause!.cause!.simpleClassName).toBe('Level3Exception');
      expect(result[0].cause!.cause!.message).toBe('Level 3 root cause');
      expect(result[0].cause!.cause!.cause).toBeUndefined();
    });

    it('GIVEN THROWABLE_KT with values in cause THEN should extract values at each level', () => {
      // GIVEN
      const outerValItem: ReadInVal = { value: 'outer detail', type: 'NOTE' };
      const innerValItem: ReadInVal = { value: 'inner detail', type: 'NOTE' };

      const throwableVal: ReadInVal = {
        value: {
          class: 'OuterException',
          message: 'Outer error',
          values: [outerValItem],
          cause: {
            class: 'InnerException',
            message: 'Inner error',
            values: [innerValItem],
          },
        },
        type: 'THROWABLE_KT',
      };
      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].values).toHaveLength(1);
      expect(result[0].values[0]).toEqual(outerValItem);
      expect(result[0].cause).toBeDefined();
      expect(result[0].cause!.values).toHaveLength(1);
      expect(result[0].cause!.values[0]).toEqual(innerValItem);
    });

    it('GIVEN class name without dots THEN should return as-is', () => {
      // GIVEN
      const throwableVal: ReadInVal = {
        value: {
          class: 'SimpleException',
          message: 'Simple error',
          values: [],
        },
        type: 'THROWABLE_KT',
      };
      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].simpleClassName).toBe('SimpleException');
    });

    it('GIVEN missing class name THEN should use empty string', () => {
      // GIVEN
      const throwableVal: ReadInVal = {
        value: {
          message: 'Error without class',
          values: [],
        },
        type: 'THROWABLE_KT',
      };
      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].simpleClassName).toBe('');
      expect(result[0].message).toBe('Error without class');
    });

    it('GIVEN cause chain exceeding max depth THEN should truncate', () => {
      // GIVEN - Build a chain deeper than MAX_CAUSE_DEPTH (20)
      let deepCause: Record<string, unknown> = {
        class: 'Level21Exception',
        message: 'Too deep',
        values: [],
      };

      // Build chain from depth 20 down to 1
      for (let i = 20; i >= 1; i--) {
        deepCause = {
          class: `Level${i}Exception`,
          message: `Level ${i}`,
          values: [],
          cause: deepCause,
        };
      }

      const throwableVal: ReadInVal = {
        value: deepCause,
        type: 'THROWABLE_KT',
      };
      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);

      // Count depth of extracted chain
      let count = 0;
      let current = result[0];
      while (current) {
        count++;
        current = current.cause!;
      }

      // Should be truncated at max depth (20 levels + root = 21 total)
      expect(count).toBeLessThanOrEqual(21);
    });

    it('GIVEN invalid cause structure THEN should skip cause and continue', () => {
      // GIVEN
      const throwableVal: ReadInVal = {
        value: {
          class: 'OuterException',
          message: 'Outer error',
          values: [],
          cause: {
            // Missing message field - invalid
            class: 'InvalidCause',
            values: [],
          },
        },
        type: 'THROWABLE_KT',
      };
      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].message).toBe('Outer error');
      expect(result[0].cause).toBeUndefined(); // Invalid cause should be skipped
    });

    it('GIVEN null cause THEN should not include cause', () => {
      // GIVEN
      const throwableVal: ReadInVal = {
        value: {
          class: 'Exception',
          message: 'Error with null cause',
          values: [],
          cause: null,
        },
        type: 'THROWABLE_KT',
      };
      const logLine = createLogLine([throwableVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].cause).toBeUndefined();
    });

    it('GIVEN ERROR_TS with cause THEN should extract cause chain', () => {
      // GIVEN - ERROR_TS can also have causes
      const errorVal: ReadInVal = {
        value: {
          name: 'TypeError',
          message: 'Type error occurred',
          stack: 'stack trace',
          cause: {
            name: 'ReferenceError',
            message: 'Variable not defined',
            stack: 'cause stack',
          },
        },
        type: 'ERROR_TS',
      };
      const logLine = createLogLine([errorVal]);

      // WHEN
      const result = ReadInLogLineUtil.collectExceptionInfo(logLine, out);

      // THEN
      expect(result).toHaveLength(1);
      expect(result[0].message).toBe('Type error occurred');
      expect(result[0].cause).toBeDefined();
      expect(result[0].cause!.message).toBe('Variable not defined');
    });
  });
});
