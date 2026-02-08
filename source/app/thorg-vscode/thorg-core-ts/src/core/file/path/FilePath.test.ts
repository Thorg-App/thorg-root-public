import { describe, it, expect } from 'vitest';
import { FilePath, FilePathConversionError } from './FilePath';
import { AbsoluteFilePath } from './AbsoluteFilePath';
import { RelativeFilePath } from './RelativeFilePath';
import { ValType } from '@thorg/core-shared';
import { PlatformDetector, PlatformType } from '../../util/platform';

describe('FilePath', () => {
  // Detect the platform once for the entire test suite
  const currentPlatform = PlatformDetector.getPlatformType();
  const isWindows = currentPlatform === PlatformType.WINDOWS;
  const isUnixLike = currentPlatform === PlatformType.UNIX_LIKE;

  describe('Platform Agnostic Tests', () => {
    describe('Factory Methods', () => {
      describe('FilePath.absolute()', () => {
        it('should create FilePath from absolute string', () => {
          const filePath = FilePath.absolute('/usr/local/bin');
          expect(filePath.path).toBe('/usr/local/bin');
          expect(filePath.isAbsolute).toBe(true);
          expect(filePath.isRelative).toBe(false);
        });

        it('should create FilePath from AbsoluteFilePath instance', () => {
          const absolutePath = new AbsoluteFilePath('/home/user/file.txt');
          const filePath = FilePath.absolute(absolutePath);
          expect(filePath.path).toBe('/home/user/file.txt');
          expect(filePath.isAbsolute).toBe(true);
          expect(filePath.isRelative).toBe(false);
        });

        it('should handle empty string', () => {
          const filePath = FilePath.absolute('');
          expect(filePath.path).toBe('');
          expect(filePath.isAbsolute).toBe(true);
        });
      });

      describe('FilePath.relative()', () => {
        it('should create FilePath from relative string', () => {
          const filePath = FilePath.relative('src/main.ts');
          expect(filePath.path).toBe('src/main.ts');
          expect(filePath.isAbsolute).toBe(false);
          expect(filePath.isRelative).toBe(true);
        });

        it('should create FilePath from RelativeFilePath instance', () => {
          const relativePath = new RelativeFilePath('config/app.json');
          const filePath = FilePath.relative(relativePath);
          expect(filePath.path).toBe('config/app.json');
          expect(filePath.isAbsolute).toBe(false);
          expect(filePath.isRelative).toBe(true);
        });

        it('should handle empty string', () => {
          const filePath = FilePath.relative('');
          expect(filePath.path).toBe('');
          expect(filePath.isRelative).toBe(true);
        });

        it('should handle dot (current directory)', () => {
          const filePath = FilePath.relative('.');
          expect(filePath.path).toBe('.');
          expect(filePath.isRelative).toBe(true);
        });

        it('should handle dotdot (parent directory)', () => {
          const filePath = FilePath.relative('..');
          expect(filePath.path).toBe('..');
          expect(filePath.isRelative).toBe(true);
        });
      });

      describe('FilePath.from()', () => {
        it('should auto-detect absolute string path', () => {
          const filePath = FilePath.from(process.cwd());
          expect(filePath.isAbsolute).toBe(true);
          expect(filePath.path).toBe(process.cwd());
        });

        it('should auto-detect relative string path', () => {
          const filePath = FilePath.from('src/main.ts');
          expect(filePath.isRelative).toBe(true);
          expect(filePath.path).toBe('src/main.ts');
        });

        it('should handle AbsoluteFilePath instance', () => {
          const absolutePath = new AbsoluteFilePath('/home/user/file.txt');
          const filePath = FilePath.from(absolutePath);
          expect(filePath.isAbsolute).toBe(true);
          expect(filePath.path).toBe('/home/user/file.txt');
        });

        it('should handle RelativeFilePath instance', () => {
          const relativePath = new RelativeFilePath('config/app.json');
          const filePath = FilePath.from(relativePath);
          expect(filePath.isRelative).toBe(true);
          expect(filePath.path).toBe('config/app.json');
        });

        it('should handle dot as relative', () => {
          const filePath = FilePath.from('.');
          expect(filePath.isRelative).toBe(true);
        });

        it('should handle dotdot as relative', () => {
          const filePath = FilePath.from('..');
          expect(filePath.isRelative).toBe(true);
        });

        it('should handle empty string as relative', () => {
          const filePath = FilePath.from('');
          expect(filePath.isRelative).toBe(true);
        });
      });
    });

    describe('Properties', () => {
      describe('path getter', () => {
        it('should return the path string for absolute path', () => {
          const filePath = FilePath.absolute('/usr/local/bin');
          expect(filePath.path).toBe('/usr/local/bin');
        });

        it('should return the path string for relative path', () => {
          const filePath = FilePath.relative('src/main.ts');
          expect(filePath.path).toBe('src/main.ts');
        });
      });

      describe('isAbsolute and isRelative flags', () => {
        it('should set isAbsolute=true, isRelative=false for absolute paths', () => {
          const filePath = FilePath.absolute('/usr/local/bin');
          expect(filePath.isAbsolute).toBe(true);
          expect(filePath.isRelative).toBe(false);
        });

        it('should set isAbsolute=false, isRelative=true for relative paths', () => {
          const filePath = FilePath.relative('src/main.ts');
          expect(filePath.isAbsolute).toBe(false);
          expect(filePath.isRelative).toBe(true);
        });
      });
    });

    describe('Conversion Methods', () => {
      describe('toAbsoluteFilePath()', () => {
        it('should convert absolute FilePath to AbsoluteFilePath', () => {
          const filePath = FilePath.absolute('/usr/local/bin');
          const absolutePath = filePath.toAbsoluteFilePath();

          expect(absolutePath).toBeInstanceOf(AbsoluteFilePath);
          expect(absolutePath.path).toBe('/usr/local/bin');
        });

        it('should throw FilePathConversionError for relative FilePath', () => {
          const filePath = FilePath.relative('src/main.ts');

          expect(() => filePath.toAbsoluteFilePath()).toThrow(FilePathConversionError);
          expect(() => filePath.toAbsoluteFilePath()).toThrow(
            'Cannot convert relative path to AbsoluteFilePath'
          );
        });

        it('should include path in error values', () => {
          const filePath = FilePath.relative('src/main.ts');

          try {
            filePath.toAbsoluteFilePath();
            expect.fail('Should have thrown FilePathConversionError');
          } catch (error) {
            expect(error).toBeInstanceOf(FilePathConversionError);
            const conversionError = error as FilePathConversionError;
            expect(conversionError.values).toBeDefined();
            expect(conversionError.values?.length).toBe(1);
            const pathVal = conversionError.values?.[0];
            expect(pathVal?.value).toBe('src/main.ts');
            expect(pathVal?.valType).toBe(ValType.PATH_STR);
            expect(pathVal?.description).toBe('attempted path');
          }
        });
      });

      describe('toRelativeFilePath()', () => {
        it('should convert relative FilePath to RelativeFilePath', () => {
          const filePath = FilePath.relative('src/main.ts');
          const relativePath = filePath.toRelativeFilePath();

          expect(relativePath).toBeInstanceOf(RelativeFilePath);
          expect(relativePath.path).toBe('src/main.ts');
        });

        it('should throw FilePathConversionError for absolute FilePath', () => {
          const filePath = FilePath.absolute('/usr/local/bin');

          expect(() => filePath.toRelativeFilePath()).toThrow(FilePathConversionError);
          expect(() => filePath.toRelativeFilePath()).toThrow(
            'Cannot convert absolute path to RelativeFilePath'
          );
        });

        it('should include path in error values', () => {
          const filePath = FilePath.absolute('/usr/local/bin');

          try {
            filePath.toRelativeFilePath();
            expect.fail('Should have thrown FilePathConversionError');
          } catch (error) {
            expect(error).toBeInstanceOf(FilePathConversionError);
            const conversionError = error as FilePathConversionError;
            expect(conversionError.values).toBeDefined();
            expect(conversionError.values?.length).toBe(1);
            const pathVal = conversionError.values?.[0];
            expect(pathVal?.value).toBe('/usr/local/bin');
            expect(pathVal?.valType).toBe(ValType.PATH_STR);
            expect(pathVal?.description).toBe('attempted path');
          }
        });
      });
    });

    describe('Utility Methods', () => {
      describe('toString()', () => {
        it('should return the path string for absolute path', () => {
          const filePath = FilePath.absolute('/usr/local/bin');
          expect(filePath.toString()).toBe('/usr/local/bin');
        });

        it('should return the path string for relative path', () => {
          const filePath = FilePath.relative('src/main.ts');
          expect(filePath.toString()).toBe('src/main.ts');
        });
      });

      describe('toVal()', () => {
        it('should create Val with default description for absolute path', () => {
          const filePath = FilePath.absolute('/usr/local/bin');
          const val = filePath.toVal();

          expect(val.value).toBe('/usr/local/bin');
          expect(val.valType).toBe(ValType.PATH_STR);
          expect(val.description).toBe('file path');
        });

        it('should create Val with default description for relative path', () => {
          const filePath = FilePath.relative('src/main.ts');
          const val = filePath.toVal();

          expect(val.value).toBe('src/main.ts');
          expect(val.valType).toBe(ValType.PATH_STR);
          expect(val.description).toBe('file path');
        });

        it('should create Val with custom description', () => {
          const filePath = FilePath.relative('config/app.json');
          const val = filePath.toVal('configuration file path');

          expect(val.value).toBe('config/app.json');
          expect(val.valType).toBe(ValType.PATH_STR);
          expect(val.description).toBe('configuration file path');
        });
      });
    });
  });

  describe.skipIf(!isUnixLike)('Unix-Like Specific Tests', () => {
    describe('FilePath.from() - Unix path detection', () => {
      it('should detect Unix absolute path', () => {
        const filePath = FilePath.from('/usr/local/bin');
        expect(filePath.isAbsolute).toBe(true);
        expect(filePath.path).toBe('/usr/local/bin');
      });

      it('should detect Unix relative path', () => {
        const filePath = FilePath.from('usr/local/bin');
        expect(filePath.isRelative).toBe(true);
        expect(filePath.path).toBe('usr/local/bin');
      });

      it('should detect root path as absolute', () => {
        const filePath = FilePath.from('/');
        expect(filePath.isAbsolute).toBe(true);
      });

      it('should detect hidden file as relative', () => {
        const filePath = FilePath.from('.bashrc');
        expect(filePath.isRelative).toBe(true);
      });

      it('should detect path with parent navigation as relative', () => {
        const filePath = FilePath.from('../config.json');
        expect(filePath.isRelative).toBe(true);
      });
    });

    describe('Conversion with Unix paths', () => {
      it('should convert Unix absolute path correctly', () => {
        const filePath = FilePath.from('/home/user/project/src/main.ts');
        expect(filePath.isAbsolute).toBe(true);

        const absolutePath = filePath.toAbsoluteFilePath();
        expect(absolutePath.path).toBe('/home/user/project/src/main.ts');
      });

      it('should convert Unix relative path correctly', () => {
        const filePath = FilePath.from('src/main.ts');
        expect(filePath.isRelative).toBe(true);

        const relativePath = filePath.toRelativeFilePath();
        expect(relativePath.path).toBe('src/main.ts');
      });
    });
  });

  describe.skipIf(!isWindows)('Windows Specific Tests', () => {
    describe('FilePath.from() - Windows path detection', () => {
      it('should detect Windows absolute path with drive letter', () => {
        const filePath = FilePath.from('C:\\Users\\Default');
        expect(filePath.isAbsolute).toBe(true);
        expect(filePath.path).toBe('C:\\Users\\Default');
      });

      it('should detect Windows relative path', () => {
        const filePath = FilePath.from('Users\\Default');
        expect(filePath.isRelative).toBe(true);
        expect(filePath.path).toBe('Users\\Default');
      });

      it('should detect UNC path as absolute', () => {
        const filePath = FilePath.from('\\\\server\\share');
        expect(filePath.isAbsolute).toBe(true);
      });

      it('should detect path with parent navigation as relative', () => {
        const filePath = FilePath.from('..\\config.json');
        expect(filePath.isRelative).toBe(true);
      });

      it('should detect drive root as absolute', () => {
        const filePath = FilePath.from('C:\\');
        expect(filePath.isAbsolute).toBe(true);
      });
    });

    describe('Conversion with Windows paths', () => {
      it('should convert Windows absolute path correctly', () => {
        const filePath = FilePath.from('C:\\Users\\Default\\project\\src\\main.ts');
        expect(filePath.isAbsolute).toBe(true);

        const absolutePath = filePath.toAbsoluteFilePath();
        expect(absolutePath.path).toBe('C:\\Users\\Default\\project\\src\\main.ts');
      });

      it('should convert Windows relative path correctly', () => {
        const filePath = FilePath.from('src\\main.ts');
        expect(filePath.isRelative).toBe(true);

        const relativePath = filePath.toRelativeFilePath();
        expect(relativePath.path).toBe('src\\main.ts');
      });

      it('should convert UNC path correctly', () => {
        const filePath = FilePath.from('\\\\server\\share\\file.txt');
        expect(filePath.isAbsolute).toBe(true);

        const absolutePath = filePath.toAbsoluteFilePath();
        expect(absolutePath.path).toBe('\\\\server\\share\\file.txt');
      });
    });
  });
});
