# Task 05: Phase 5 - Enforcement and Packaging Updates

**Status:** DONE
**Phase:** Phase 5
**Depends On:** Task 04 (Workspace Dependencies)
**High-Level Reference:** [vsc-modular-packages-high-level.md](../../vsc-modular-packages-high-level.md#phase-5-add-enforcement-and-packaging-updates)

## Goal

Add tooling to enforce browser-safe constraints, version consistency, and fix VSCode extension packaging with workspaces.

## Requirements

### 1. ESLint Browser-Safe Enforcement

Prevent Node.js imports in browser-safe packages.

**Browser-Safe Packages (NO Node.js imports):**
- `@thorg/core-shared`
- `@thorg/presentation`
- `@thorg/vscode-shared`
- `@thorg/kotlin-core-shared`
- `webview/`

**Node.js Allowed:**
- `@thorg/core`
- `@thorg/kotlin-core-nodejs`
- `src/` (extension host)

**eslint.config.js (flat config):**
```javascript
const nodeBuiltins = [
  'assert', 'buffer', 'child_process', 'cluster', 'crypto', 'dgram', 'dns',
  'domain', 'events', 'fs', 'http', 'https', 'module', 'net', 'os', 'path',
  'punycode', 'querystring', 'readline', 'repl', 'stream', 'string_decoder',
  'timers', 'tls', 'tty', 'url', 'util', 'vm', 'zlib',
  'node:*'
];

export default [
  // Browser-safe packages: no Node.js imports
  {
    files: [
      'thorg-core-shared-ts/**/*.ts',
      'thorg-presentation/**/*.ts',
      'thorg-vscode-shared-ts/**/*.ts',
      'webview/**/*.ts',
      'webview/**/*.tsx'
    ],
    rules: {
      'no-restricted-imports': ['error', {
        paths: nodeBuiltins,
        patterns: ['node:*']
      }]
    }
  },
  // Node.js packages: no restrictions
  {
    files: ['thorg-core-ts/**/*.ts', 'src/**/*.ts'],
    rules: {
      'no-restricted-imports': 'off'
    }
  }
];
```

### 2. Version Consistency Check

Add CI check for mismatched dependency versions across workspaces.

**Install:**
```bash
npm install --save-dev check-dependency-version-consistency
```

**package.json:**
```json
{
  "scripts": {
    "check:deps": "check-dependency-version-consistency ."
  }
}
```

**Root package.json overrides (optional):**
```json
{
  "dependencies": {
    "lodash": "^4.17.21"
  },
  "overrides": {
    "lodash": "$lodash"
  }
}
```

### 3. VSCE Packaging Fix

Fix `vsce` incompatibility with npm workspaces by using `--no-dependencies`.

**package.json:**
```json
{
  "scripts": {
    "vscode:prepublish": "npm run compile && webpack --mode production",
    "package": "vsce package --no-dependencies",
    "publish": "vsce publish --no-dependencies"
  }
}
```

**build.sh:**
```bash
vsce package --no-dependencies
```

**Why this works:**
- Webpack bundles all code (including workspace packages) into self-contained files
- The `.vsix` package doesn't need `node_modules` at runtime
- `--no-dependencies` tells vsce to skip npm list (which fails with workspaces)

### 4. Periodic Deduplication

Add npm dedupe to workflow:
```bash
npm dedupe
# Or during install:
npm install --prefer-dedupe
```

## Acceptance Criteria

### ESLint
- [ ] ESLint config includes `no-restricted-imports` for browser-safe packages
- [ ] Attempting to import `fs` in `thorg-core-shared-ts` fails lint
- [ ] Importing `fs` in `thorg-core-ts` succeeds lint

### Version Consistency
- [ ] `check-dependency-version-consistency` installed
- [ ] `npm run check:deps` script exists and runs
- [ ] CI pipeline includes dependency version check

### VSCE Packaging
- [ ] `package.json` package script uses `--no-dependencies`
- [ ] `build.sh` uses `--no-dependencies`
- [ ] `vsce package` succeeds
- [ ] Generated `.vsix` works when installed

### General
- [ ] `./compile.sh` succeeds
- [ ] `npm run test` passes

## Files to Modify

- `eslint.config.js` (or `.eslintrc.*`)
- `package.json` (root - scripts, devDependencies, overrides)
- `build.sh`

## Notes

- This is the final cleanup phase
- Browser-safe enforcement can catch existing violations - fix them first
- The vsce fix is critical - extension won't package without it
