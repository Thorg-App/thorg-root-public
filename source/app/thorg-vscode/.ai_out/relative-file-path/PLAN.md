# FilePath Abstraction Design Plan

## Executive Summary

This plan designs a `FilePath` abstraction that can carry both absolute and relative file paths with type-safe conversions between them.

## Current State Analysis

### Existing `AbsoluteFilePath` Class
Located at: `thorg-core-ts/src/core/file/path/AbsoluteFilePath.ts`

Key characteristics:
- **Immutable** class with `private readonly absolutePath: string`
- **Rich API**: `path` getter, `name()`, `parent()`, `resolve()`, `contains()`
- **Async file operations**: `existsAsync()`, `deleteIfExists()`, `verifyExistsAsync()`, `verifyIsFileAsync()`, `verifyIsDirectoryAsync()`
- **Utility**: `toString()`, `toVal()`
- **Heavily used**: 50+ usages across the codebase

### Existing `Directory` Class
Located at: `thorg-core-ts/src/core/file/directory/Directory.ts`

Key characteristics:
- Wraps `AbsoluteFilePath` internally
- Has `resolve(relativePath: string): AbsoluteFilePath` method
- Implements `IDirectory` interface

---

## Recommended Design: Wrapper Class Approach

### Architecture Overview

```
thorg-core-ts/src/core/file/path/
  |-- AbsoluteFilePath.ts      (existing, unchanged)
  |-- RelativeFilePath.ts      (NEW)
  |-- FilePath.ts              (NEW)
  |-- index.ts                 (updated exports)
```

### 1. `RelativeFilePath` Class (NEW)

```typescript
// thorg-core-ts/src/core/file/path/RelativeFilePath.ts

import * as nodePath from 'path';
import { Val, ValType } from 'thorg-core-shared-ts';
import { AbsoluteFilePath } from './AbsoluteFilePath';
import { Directory } from '../directory/Directory';

/**
 * Represents a relative file system path.
 * Immutable.
 */
export class RelativeFilePath {
  constructor(private readonly relativePath: string) {
    if (nodePath.isAbsolute(relativePath)) {
      throw new Error(`Path is absolute, expected relative: path=[${relativePath}]`);
    }
  }

  public get path(): string {
    return this.relativePath;
  }

  public name(): string {
    return nodePath.basename(this.relativePath);
  }

  public toAbsoluteFilePath(baseDirectory: Directory): AbsoluteFilePath {
    return baseDirectory.resolve(this.relativePath);
  }

  public resolveAgainst(basePath: AbsoluteFilePath): AbsoluteFilePath {
    return basePath.resolve(this.relativePath);
  }

  public toString(): string {
    return this.relativePath;
  }

  public toVal(description?: string): Val {
    return new Val(this.relativePath, ValType.PATH_STR, description ?? 'relative path');
  }
}
```

### 2. `FilePath` Class (NEW)

```typescript
// thorg-core-ts/src/core/file/path/FilePath.ts

import * as nodePath from 'path';
import { Val, ValType, ThorgBaseError } from 'thorg-core-shared-ts';
import { AbsoluteFilePath } from './AbsoluteFilePath';
import { RelativeFilePath } from './RelativeFilePath';

/**
 * Error thrown when attempting invalid FilePath conversions.
 */
export class FilePathConversionError extends ThorgBaseError {
  constructor(message: string, pathValue: string) {
    super({
      message,
      values: [new Val(pathValue, ValType.PATH_STR, 'attempted path')],
    });
    this.name = FilePathConversionError.name;
    Object.setPrototypeOf(this, FilePathConversionError.prototype);
  }
}

/**
 * A file path that can be either absolute or relative.
 * Provides type-safe conversion methods.
 */
export class FilePath {
  private constructor(
    private readonly pathString: string,
    private readonly _isAbsolute: boolean
  ) {}

  // Factory Methods
  public static absolute(path: string | AbsoluteFilePath): FilePath { ... }
  public static relative(path: string | RelativeFilePath): FilePath { ... }
  public static from(path: string | AbsoluteFilePath | RelativeFilePath): FilePath { ... }

  // Properties
  public get path(): string { return this.pathString; }
  public get isAbsolute(): boolean { return this._isAbsolute; }
  public get isRelative(): boolean { return !this._isAbsolute; }

  // Conversion Methods
  public toAbsoluteFilePath(): AbsoluteFilePath { /* throws if relative */ }
  public toRelativeFilePath(): RelativeFilePath { /* throws if absolute */ }

  // Utility
  public toString(): string { return this.pathString; }
  public toVal(description?: string): Val { ... }
}
```

---

## Testing Strategy

### Unit Tests for `RelativeFilePath`
File: `RelativeFilePath.test.ts`

- Constructor validation (accepts relative, throws for absolute)
- `path` getter
- `name()` method
- `toAbsoluteFilePath()` with Directory
- `resolveAgainst()` with AbsoluteFilePath
- `toVal()` method

### Unit Tests for `FilePath`
File: `FilePath.test.ts`

- `FilePath.absolute()` factory
- `FilePath.relative()` factory
- `FilePath.from()` auto-detection
- `isAbsolute`/`isRelative` properties
- `toAbsoluteFilePath()` - success and error cases
- `toRelativeFilePath()` - success and error cases

---

## Implementation Sequence

1. Create `RelativeFilePath.ts`
2. Create `RelativeFilePath.test.ts`
3. Create `FilePath.ts` with `FilePathConversionError`
4. Create `FilePath.test.ts`
5. Update `index.ts` exports
6. Run full test suite

---

## Design Rationale

### Why Not Modify `AbsoluteFilePath`?
- 50+ usages across codebase
- Would require extensive refactoring
- Current design is working well
- Adding inheritance would violate "composition over inheritance" principle

### Why a Separate `FilePath` Class vs Union Type?
- Union type doesn't provide the `isRelative`/`isAbsolute` API cleanly
- `FilePath` class allows adding utility methods
- Matches the "be classy" guidance in CLAUDE.md

### PARETO Alternative
If full `FilePath` wrapper seems over-engineered:
1. Just create `RelativeFilePath` class
2. Use union type `type FilePath = AbsoluteFilePath | RelativeFilePath`
3. Add type guards `isAbsoluteFilePath()` and `isRelativeFilePath()`

This delivers 80% of value with less code.
