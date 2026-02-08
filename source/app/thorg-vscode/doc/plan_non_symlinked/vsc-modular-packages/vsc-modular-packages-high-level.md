# Modular Packages: High-Level Design

## Overview

This document describes the approach to convert thorg-vscode's internal libraries into proper npm workspace packages, enabling explicit dependency management and future extensibility.

**Task Files:** Individual implementation tasks are in [tasks/todo/](./tasks/todo/).

## Current State

Single `package.json` with internal libraries as directories:
- Libraries compiled via TypeScript project references (`tsc --build`)
- Imports resolved via `tsconfig.json` path aliases
- Dependency rules enforced by convention/lint rules

```
thorg-vscode/
├── package.json              # Single package.json, all deps here
├── tsconfig.json             # Path aliases: "thorg-core-ts": ["thorg-core-ts/dist/index"]
├── thorg-core-shared-ts/     # No package.json
├── thorg-core-ts/            # No package.json
├── thorg-presentation/       # No package.json
└── thorg-vscode-shared-ts/   # No package.json
```

**Limitations:**
- External packages (future modules) can't easily depend on internal libraries
- Dependency constraints implicit (enforced by lint, not npm)
- All dependencies in one flat list

## Target State

Each library becomes a proper npm workspace package:

```
thorg-vscode/
├── package.json              # Declares workspaces, shared devDeps
├── tsconfig.json             # Base config, no path aliases needed
│
├── thorg-core-shared-ts/
│   └── package.json          # @thorg/core-shared
│
├── thorg-core-ts/
│   └── package.json          # @thorg/core, depends on @thorg/core-shared
│
├── thorg-presentation/
│   └── package.json          # @thorg/presentation, depends on @thorg/core-shared
│
├── thorg-vscode-shared-ts/
│   └── package.json          # @thorg/vscode-shared
│
├── kotlin-libs/              # KotlinJS libraries (also workspaces)
│   ├── thorgCoreShared/      # @thorg/kotlin-core-shared
│   └── thorgCoreNodeJS/      # @thorg/kotlin-core-nodejs
│
├── src/                      # Main extension code (not a workspace)
└── webview/                  # Webview entry (not a workspace)
```

## Package Dependency Graph

```
                    ┌──────────────────────────┐
                    │ @thorg/kotlin-core-shared│  ← KotlinJS (browser-safe)
                    └────────────┬─────────────┘
                                 │
              ┌──────────────────┼──────────────────┐
              │                  │                  │
              ▼                  ▼                  ▼
    ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐
    │@thorg/core-shared│  │ @thorg/         │  │@thorg/kotlin-   │
    │ (browser-safe)  │  │ presentation    │  │core-nodejs      │
    └────────┬────────┘  └────────┬────────┘  └────────┬────────┘
             │                    │                    │
             └────────────────────┼────────────────────┘
                                  │
                                  ▼
                        ┌─────────────────┐
                        │  @thorg/core    │  ← Node.js context
                        └────────┬────────┘
                                 │
                    ┌────────────┴────────────┐
                    │                         │
                    ▼                         ▼
          ┌─────────────────┐      ┌──────────────────┐
          │@thorg/vscode-   │      │   thorg-vscode   │
          │shared           │      │   (root)         │
          └─────────────────┘      └──────────────────┘
```

**Dependency Rules (enforced by npm):**
- `@thorg/core-shared` → depends on `@thorg/kotlin-core-shared`
- `@thorg/core` → depends on `@thorg/core-shared`, `@thorg/kotlin-core-nodejs`
- `@thorg/presentation` → depends on `@thorg/core-shared`
- `@thorg/vscode-shared` → depends on `@thorg/core-shared`
- Root `thorg-vscode` → depends on all of the above

## Package Naming Convention

| Directory | Package Name |
|-----------|--------------|
| `thorg-core-shared-ts` | `@thorg/core-shared` |
| `thorg-core-ts` | `@thorg/core` |
| `thorg-presentation` | `@thorg/presentation` |
| `thorg-vscode-shared-ts` | `@thorg/vscode-shared` |
| `kotlin-libs/thorgCoreShared` | `@thorg/kotlin-core-shared` |
| `kotlin-libs/thorgCoreNodeJS` | `@thorg/kotlin-core-nodejs` |

All packages marked `"private": true` - not published to npm.

## How NPM Workspaces Work

> **Prerequisite**: npm v7+ required for workspace support.

### Workspace Resolution

For workspace package dependencies, use `"*"` as the version:

| Syntax | Meaning |
|--------|---------|
| `"*"` | npm resolves to local workspace package via symlink |
| `"^1.0.0"` (normal) | Fetch from npm registry |

> **Note:** The `workspace:*` protocol is a pnpm/yarn feature, not npm. Use `"*"` for npm workspaces.

### Symlink Resolution

When you run `npm install`, npm creates symlinks:

```
node_modules/@thorg/core-shared  →  ../thorg-core-shared-ts
```

Changes to source are immediately visible - no reinstall needed.

## What Changes

| Aspect | Current | With Workspaces |
|--------|---------|-----------------|
| Imports in code | `import { Out } from 'thorg-core-shared-ts'` | `import { Out } from '@thorg/core-shared'` |
| Dependency resolution | tsconfig path aliases | npm symlinks |
| Dependency constraints | Lint rules | npm (can't add invalid dep) |
| `npm install` | Single install | Single install (unchanged) |
| TypeScript build | `tsc --build` with references | Same (unchanged) |

## Browser-Safe Packages

| Package | Context | Node.js Allowed |
|---------|---------|-----------------|
| `@thorg/core-shared` | Browser + Node | No |
| `@thorg/presentation` | Browser | No |
| `@thorg/vscode-shared` | Browser + Node | No |
| `@thorg/kotlin-core-shared` | Browser + Node | No |
| `@thorg/core` | Node only | Yes |
| `@thorg/kotlin-core-nodejs` | Node only | Yes |

## Key Design Decisions

### Webview as Non-Workspace

Webview will NOT become a workspace package because:
1. It's not a reusable library - it's a bundled application entry point
2. It has no consumers - only webpack bundles it
3. Its output is a single bundle, not an importable module

Webview consumes workspace packages via `node_modules` symlinks.

### KotlinJS as Workspace Packages

KotlinJS libraries become workspace packages to:
1. Enable explicit dependency declaration
2. Allow workspace packages to depend on them properly
3. Leverage npm's symlink resolution

### VSCE + Workspaces

The `vsce` tool has known incompatibility with npm workspaces. Solution: use `--no-dependencies` flag since everything is bundled via webpack.

## Benefits

1. **Explicit dependencies** - npm enforces the graph, not just lint
2. **Future extensibility** - new packages can easily depend on existing ones
3. **Standard tooling** - any npm-aware tool understands the structure
4. **Cleaner imports** - `@thorg/core-shared` vs path alias magic
5. **Independent testing** - each package can have isolated test runs

---

## Migration Tasks

Individual task files with detailed requirements and acceptance criteria:

| Task | Phase | Description |
|------|-------|-------------|
| [00-prerequisites-gradle-kotlinjs.md](./tasks/done/00-prerequisites-gradle-kotlinjs.md) | Prerequisites | Update Gradle to generate scoped KotlinJS package names |
| [01-phase1-add-package-json.md](./tasks/done/01-phase1-add-package-json.md) | Phase 1 | Add package.json to each TS library |
| [02-phase2-enable-workspaces.md](./tasks/done/02-phase2-enable-workspaces.md) | Phase 2 | Enable npm workspaces in root |
| [03-phase3-update-imports.md](./tasks/done/03-phase3-update-imports.md) | Phase 3 | Update imports and remove aliases |
| [04-phase4-workspace-dependencies.md](./tasks/done/04-phase4-workspace-dependencies.md) | Phase 4 | Add explicit workspace dependencies |
| [05-phase5-enforcement-packaging.md](./tasks/done/05-phase5-enforcement-packaging.md) | Phase 5 | ESLint enforcement, version consistency, vsce fix |

### Task Dependency Order

```
00-prerequisites-gradle-kotlinjs
         │
         ▼
01-phase1-add-package-json
         │
         ▼
02-phase2-enable-workspaces
         │
         ▼
03-phase3-update-imports
         │
         ▼
04-phase4-workspace-dependencies
         │
         ▼
05-phase5-enforcement-packaging
```

---

## Best Practices Summary

**Essential (Must Do):**
- Add `"private": true` to all workspace package.json files
- Use `@thorg/` scope for all packages
- Use `"*"` for internal workspace dependencies (npm resolves to local package via symlink)
- Enable `composite: true` in all package tsconfigs
- Configure ESLint `no-restricted-imports` for browser-safe packages
- Add `--no-dependencies` to vsce commands
- Keep shared devDependencies in root package.json
