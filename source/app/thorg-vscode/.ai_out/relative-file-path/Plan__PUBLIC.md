# Plan - Public Context

## Key Design Decisions

1. **Approach**: Wrapper class design with `FilePath` wrapper and separate `RelativeFilePath` class
2. **AbsoluteFilePath**: Kept unchanged to avoid breaking 50+ usages
3. **Error handling**: `FilePathConversionError` extending `ThorgBaseError`
4. **Factory methods**: `FilePath.absolute()`, `FilePath.relative()`, `FilePath.from()`

## Files to Create

- `thorg-core-ts/src/core/file/path/RelativeFilePath.ts`
- `thorg-core-ts/src/core/file/path/RelativeFilePath.test.ts`
- `thorg-core-ts/src/core/file/path/FilePath.ts`
- `thorg-core-ts/src/core/file/path/FilePath.test.ts`
- Update: `thorg-core-ts/src/core/file/path/index.ts`

## PARETO Option Noted

A simpler alternative: Just `RelativeFilePath` + union type + type guards.
This delivers 80% of value but doesn't provide `isAbsolute`/`isRelative` properties on a single type.

## Critical Patterns Found

- Tests use vitest with `describe.skipIf` for platform-specific tests
- Errors extend `ThorgBaseError` with structured `Val` data
- `Directory.resolve(relativePath: string)` already exists
