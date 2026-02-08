# Task 01: Phase 1 - Add package.json to Each Library

**Status:** DONE
**Phase:** Phase 1
**High-Level Reference:** [vsc-modular-packages-high-level.md](../../vsc-modular-packages-high-level.md#phase-1-add-packagejson-to-each-library)

## Goal

Add minimal `package.json` files to each TypeScript library, preparing them to become npm workspace packages.

## Libraries to Update

| Directory | Package Name |
|-----------|--------------|
| `thorg-core-shared-ts` | `@thorg/core-shared` |
| `thorg-core-ts` | `@thorg/core` |
| `thorg-presentation` | `@thorg/presentation` |
| `thorg-vscode-shared-ts` | `@thorg/vscode-shared` |

## Requirements

### Package.json Template

Each library gets a `package.json` following this pattern:

```json
{
  "name": "@thorg/<package-name>",
  "version": "0.0.1",
  "private": true,
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  },
  "scripts": {
    "build": "tsc --build",
    "test": "vitest run"
  }
}
```

### Specific Packages

**thorg-core-shared-ts/package.json:**
```json
{
  "name": "@thorg/core-shared",
  "version": "0.0.1",
  "private": true,
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  }
}
```

**thorg-core-ts/package.json:**
```json
{
  "name": "@thorg/core",
  "version": "0.0.1",
  "private": true,
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  }
}
```

**thorg-presentation/package.json:**
```json
{
  "name": "@thorg/presentation",
  "version": "0.0.1",
  "private": true,
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  }
}
```

**thorg-vscode-shared-ts/package.json:**
```json
{
  "name": "@thorg/vscode-shared",
  "version": "0.0.1",
  "private": true,
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  }
}
```

## Acceptance Criteria

- [x] Each of the 4 TS libraries has a `package.json` file
- [x] All `package.json` files have `"private": true`
- [x] All use `@thorg/` scoped naming
- [x] Existing tsconfig path aliases continue working
- [x] `./compile.sh` succeeds
- [x] `npm run test` passes (pre-existing unrelated test failure)

## Files to Create

- `thorg-core-shared-ts/package.json`
- `thorg-core-ts/package.json`
- `thorg-presentation/package.json`
- `thorg-vscode-shared-ts/package.json`

## Notes

- Do NOT add dependencies yet - that's Phase 4
- Keep existing tsconfig paths working for backward compatibility
- The `exports` field enables modern ESM resolution
