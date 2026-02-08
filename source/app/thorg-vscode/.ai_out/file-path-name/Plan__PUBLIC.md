# Implementation Plan for `FilePath.name()` Method

## Summary
Add a `FilePath.name()` method with lazy caching that works on both Unix and Windows.

## Design Decision

### 1. FilePath.name() Method

**Implementation approach:**
- Use `path.basename()` from Node's path module (handles cross-platform automatically)
- Lazy cache the result using `null` sentinel pattern
- Method (not getter) - following existing `parent()` pattern

```typescript
private cachedName: string | null = null;

public name(): string {
  if (this.cachedName === null) {
    this.cachedName = path.basename(this.absolutePath);
  }
  return this.cachedName;
}
```

### 2. Test Structure

Following existing patterns in `AbsoluteFilePath.test.ts`:

**Platform Agnostic Tests:**
- Empty path returns empty string
- Caching works (repeated calls return same value)
- Current directory path (".")

**Unix-Like Specific Tests (`describe.skipIf(!isUnixLike)`):**
- Filename from absolute path
- Directory name from directory path
- Trailing slash handling
- Root path ("/") returns empty string
- Hidden files (dotfiles)

**Windows Specific Tests (`describe.skipIf(!isWindows)`):**
- Filename from absolute path
- Directory name from directory path
- Trailing backslash handling
- Drive root ("C:\\") returns empty string
- UNC paths

### 3. Fix CombinedLogsCollectorImpl.test.ts

**Before (line 214):**
```typescript
const filename = result.outputFilePath.path.split('/').pop() as string;
```

**After:**
```typescript
const filename = result.outputFilePath.name();
```

## Implementation Sequence

1. Add `cachedName` property and `name()` method to `FilePath.ts`
2. Add tests for `name()` in `AbsoluteFilePath.test.ts`
3. Update `CombinedLogsCollectorImpl.test.ts` line 214
4. Run `./compile.sh` and tests to verify

## Files to Modify

| File | Change |
|------|--------|
| `thorg-core-ts/src/core/file/path/FilePath.ts` | Add `cachedName` property and `name()` method |
| `thorg-core-ts/src/core/file/path/AbsoluteFilePath.test.ts` | Add tests for `name()` method |
| `thorg-core-ts/src/core/logging/combinedLogs/CombinedLogsCollectorImpl.test.ts` | Replace `.split('/').pop()` with `.name()` |
