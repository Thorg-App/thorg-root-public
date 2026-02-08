import { describe, it, expect, beforeAll, afterAll, beforeEach, afterEach } from 'vitest';
import { JsonFile } from './JsonFile';
import { AbsoluteFilePath } from '../path/AbsoluteFilePath';
import { FileError } from '../exception/FileError';
import * as fs from 'fs/promises';
import * as path from 'path';
import * as os from 'os';

describe('JsonFile (Integration Tests)', () => {
  let baseTestTmpDir: string;
  let currentTestTmpDir: string;

  beforeAll(async () => {
    // Create a unique base temporary directory for all tests in this suite
    baseTestTmpDir = path.join(
      os.tmpdir(),
      `thorg-json-file-tests-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`
    );
    await fs.mkdir(baseTestTmpDir, { recursive: true });
  });

  afterAll(async () => {
    // Clean up the base temporary directory after all tests are done
    if (baseTestTmpDir) {
      await fs.rm(baseTestTmpDir, { recursive: true, force: true });
    }
  });

  beforeEach(async () => {
    // Create a unique temporary directory for the current test
    const testId = `test-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`;
    currentTestTmpDir = path.join(baseTestTmpDir, testId);
    await fs.mkdir(currentTestTmpDir, { recursive: true });
  });

  afterEach(async () => {
    // Clean up the current test's temporary directory
    if (currentTestTmpDir) {
      await fs.rm(currentTestTmpDir, { recursive: true, force: true });
    }
  });

  describe('GIVEN a valid JSON file', () => {
    describe('WHEN reading simple JSON object', () => {
      it('THEN should parse and return the JSON content correctly', async () => {
        // GIVEN
        const testData = { name: 'John', age: 30, active: true };
        const filePath = path.join(currentTestTmpDir, 'simple.json');
        await fs.writeFile(filePath, JSON.stringify(testData, null, 2));

        const jsonFile = new JsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await jsonFile.readJson<typeof testData>();

        // THEN
        expect(result).toEqual(testData);
        expect(result.name).toBe('John');
        expect(result.age).toBe(30);
        expect(result.active).toBe(true);
      });
    });

    describe('WHEN reading JSON array', () => {
      it('THEN should parse and return the array correctly', async () => {
        // GIVEN
        const testData = [
          { id: 1, name: 'Item 1' },
          { id: 2, name: 'Item 2' },
          { id: 3, name: 'Item 3' },
        ];
        const filePath = path.join(currentTestTmpDir, 'array.json');
        await fs.writeFile(filePath, JSON.stringify(testData));

        const jsonFile = new JsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await jsonFile.readJson<typeof testData>();

        // THEN
        expect(result).toEqual(testData);
        expect(Array.isArray(result)).toBe(true);
        expect(result).toHaveLength(3);
        expect(result[0].name).toBe('Item 1');
      });
    });

    describe('WHEN reading nested JSON object', () => {
      it('THEN should parse complex nested structures correctly', async () => {
        // GIVEN
        const testData = {
          user: {
            profile: {
              name: 'Alice',
              preferences: {
                theme: 'dark',
                notifications: true,
              },
            },
            contacts: ['bob@example.com', 'charlie@example.com'],
          },
          metadata: {
            version: '1.0.0',
            lastModified: '2024-01-01T00:00:00Z',
          },
        };
        const filePath = path.join(currentTestTmpDir, 'nested.json');
        await fs.writeFile(filePath, JSON.stringify(testData, null, 2));

        const jsonFile = new JsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await jsonFile.readJson<typeof testData>();

        // THEN
        expect(result).toEqual(testData);
        expect(result.user.profile.name).toBe('Alice');
        expect(result.user.profile.preferences.theme).toBe('dark');
        expect(result.user.contacts).toHaveLength(2);
        expect(result.metadata.version).toBe('1.0.0');
      });
    });

    describe('WHEN reading empty JSON object', () => {
      it('THEN should return empty object', async () => {
        // GIVEN
        const testData = {};
        const filePath = path.join(currentTestTmpDir, 'empty.json');
        await fs.writeFile(filePath, JSON.stringify(testData));

        const jsonFile = new JsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await jsonFile.readJson<typeof testData>();

        // THEN
        expect(result).toEqual({});
        expect(Object.keys(result)).toHaveLength(0);
      });
    });
  });

  describe('GIVEN an invalid JSON file', () => {
    describe('WHEN reading malformed JSON', () => {
      it('THEN should throw FileError with appropriate message and cause', async () => {
        // GIVEN
        const invalidJson = '{ "name": "John", "age": 30, }'; // trailing comma makes it invalid
        const filePath = path.join(currentTestTmpDir, 'invalid.json');
        await fs.writeFile(filePath, invalidJson);

        const jsonFile = new JsonFile(new AbsoluteFilePath(filePath));

        // WHEN & THEN
        await expect(jsonFile.readJson()).rejects.toThrow(FileError);

        try {
          await jsonFile.readJson();
        } catch (error) {
          expect(error).toBeInstanceOf(FileError);
          if (error instanceof FileError) {
            expect(error.message).toContain('Failed to parse JSON from file.');
            expect(error.message).toContain(filePath); // Should contain the file path in the message
            expect(error.filePath).toBe(filePath);
            expect(error.cause).toBeInstanceOf(SyntaxError);
          }
        }
      });
    });

    describe('WHEN reading file with invalid JSON syntax', () => {
      it('THEN should throw FileError for unclosed brackets', async () => {
        // GIVEN
        const invalidJson = '{ "name": "John", "data": { "incomplete": true';
        const filePath = path.join(currentTestTmpDir, 'unclosed.json');
        await fs.writeFile(filePath, invalidJson);

        const jsonFile = new JsonFile(new AbsoluteFilePath(filePath));

        // WHEN & THEN
        await expect(jsonFile.readJson()).rejects.toThrow(FileError);
      });
    });

    describe('WHEN reading plain text file as JSON', () => {
      it('THEN should throw FileError', async () => {
        // GIVEN
        const plainText = 'This is just plain text, not JSON';
        const filePath = path.join(currentTestTmpDir, 'plaintext.json');
        await fs.writeFile(filePath, plainText);

        const jsonFile = new JsonFile(new AbsoluteFilePath(filePath));

        // WHEN & THEN
        await expect(jsonFile.readJson()).rejects.toThrow(FileError);

        try {
          await jsonFile.readJson();
        } catch (error) {
          expect(error).toBeInstanceOf(FileError);
          if (error instanceof FileError) {
            expect(error.message).toContain('Failed to parse JSON from file.');
            expect(error.message).toContain(filePath); // Should contain the file path in the message
            expect(error.cause).toBeInstanceOf(SyntaxError);
          }
        }
      });
    });
  });

  describe('GIVEN a non-existent file', () => {
    describe('WHEN attempting to read JSON', () => {
      it('THEN should throw error from underlying file read operation', async () => {
        // GIVEN
        const nonExistentPath = path.join(currentTestTmpDir, 'does-not-exist.json');
        const jsonFile = new JsonFile(new AbsoluteFilePath(nonExistentPath));

        // WHEN & THEN
        await expect(jsonFile.readJson()).rejects.toThrow();

        try {
          await jsonFile.readJson();
        } catch (error) {
          // The error should come from the underlying readText() method in AsgardFile
          expect(error).toBeInstanceOf(Error);
          if (error instanceof Error) {
            expect(error.message).toMatch(/ENOENT|no such file or directory/i);
          }
        }
      });
    });
  });

  describe('GIVEN special JSON values', () => {
    describe('WHEN reading JSON with null values', () => {
      it('THEN should preserve null values correctly', async () => {
        // GIVEN
        const testData = { value: null, optional: undefined, zero: 0, empty: '' };
        // Note: undefined will be omitted by JSON.stringify
        const expectedData = { value: null, zero: 0, empty: '' };
        const filePath = path.join(currentTestTmpDir, 'nulls.json');
        await fs.writeFile(filePath, JSON.stringify(testData));

        const jsonFile = new JsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await jsonFile.readJson<typeof expectedData>();

        // THEN
        expect(result).toEqual(expectedData);
        expect(result.value).toBeNull();
        expect(result.zero).toBe(0);
        expect(result.empty).toBe('');
        expect('optional' in result).toBe(false); // undefined values are not serialized
      });
    });

    describe('WHEN reading JSON with boolean and numeric edge cases', () => {
      it('THEN should handle edge cases correctly', async () => {
        // GIVEN
        const testData = {
          boolTrue: true,
          boolFalse: false,
          numberZero: 0,
          numberNegative: -42,
          numberFloat: 3.14159,
          numberScientific: 1.23e-4,
          stringNumber: '123',
          stringBoolean: 'true',
        };
        const filePath = path.join(currentTestTmpDir, 'edge-cases.json');
        await fs.writeFile(filePath, JSON.stringify(testData));

        const jsonFile = new JsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await jsonFile.readJson<typeof testData>();

        // THEN
        expect(result).toEqual(testData);
        expect(result.boolTrue).toBe(true);
        expect(result.boolFalse).toBe(false);
        expect(result.numberZero).toBe(0);
        expect(result.numberNegative).toBe(-42);
        expect(result.numberFloat).toBeCloseTo(3.14159);
        expect(result.numberScientific).toBeCloseTo(0.000123);
        expect(result.stringNumber).toBe('123'); // Should remain as string
        expect(result.stringBoolean).toBe('true'); // Should remain as string
      });
    });
  });

  describe('GIVEN file with UTF-8 content', () => {
    describe('WHEN reading JSON with Unicode characters', () => {
      it('THEN should handle Unicode correctly', async () => {
        // GIVEN
        const testData = {
          emoji: '🚀✨',
          chinese: '你好世界',
          arabic: 'مرحبا بالعالم',
          special: 'Special chars: àáâãäåæçèéêë',
          unicode: '\u0048\u0065\u006C\u006C\u006F', // "Hello" in Unicode
        };
        const filePath = path.join(currentTestTmpDir, 'unicode.json');
        await fs.writeFile(filePath, JSON.stringify(testData, null, 2), 'utf-8');

        const jsonFile = new JsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await jsonFile.readJson<typeof testData>();

        // THEN
        expect(result).toEqual(testData);
        expect(result.emoji).toBe('🚀✨');
        expect(result.chinese).toBe('你好世界');
        expect(result.arabic).toBe('مرحبا بالعالم');
        expect(result.unicode).toBe('Hello');
      });
    });
  });
});
