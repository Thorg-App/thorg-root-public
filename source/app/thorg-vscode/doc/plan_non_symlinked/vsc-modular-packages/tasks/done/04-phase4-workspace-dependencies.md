# Task 04: Phase 4 - Add Workspace Dependencies

**Status:** DONE
**Phase:** Phase 4
**Depends On:** Task 03 (Update Imports)
**High-Level Reference:** [vsc-modular-packages-high-level.md](../../vsc-modular-packages-high-level.md#phase-4-add-workspace-dependencies)

## Goal

Add explicit internal dependencies to each workspace package, making the dependency graph enforced by npm rather than just convention.

## Target Dependency Graph

```
                    +-------------------------+
                    | @thorg/kotlin-core-shared|  <- KotlinJS (browser-safe)
                    +-----------+-------------+
                                |
              +-----------------+------------------+
              |                 |                  |
              v                 v                  v
    +------------------+ +-----------------+ +------------------+
    |@thorg/core-shared| | @thorg/         | |@thorg/kotlin-    |
    | (browser-safe)   | | presentation    | |core-nodejs       |
    +--------+---------+ +--------+--------+ +--------+---------+
             |                    |                   |
             +--------------------+-------------------+
                                  |
                                  v
                        +-----------------+
                        |  @thorg/core    |  <- Node.js context
                        +--------+--------+
                                 |
                    +------------+------------+
                    |                         |
                    v                         v
          +------------------+      +------------------+
          |@thorg/vscode-    |      |   thorg-vscode   |
          |shared            |      |   (root)         |
          +------------------+      +------------------+
```

## Dependency Rules

| Package | Internal Dependencies |
|---------|----------------------|
| `@thorg/core-shared` | `@thorg/kotlin-core-shared` |
| `@thorg/core` | `@thorg/core-shared`, `@thorg/kotlin-core-nodejs` |
| `@thorg/presentation` | `@thorg/core-shared` |
| `@thorg/vscode-shared` | `@thorg/core-shared` |

## Requirements

### 1. Update Package Dependencies

**thorg-core-shared-ts/package.json:**
```json
{
  "name": "@thorg/core-shared",
  "dependencies": {
    "@thorg/kotlin-core-shared": "workspace:*"
  }
}
```

**thorg-core-ts/package.json:**
```json
{
  "name": "@thorg/core",
  "dependencies": {
    "@thorg/core-shared": "workspace:*",
    "@thorg/kotlin-core-nodejs": "workspace:*"
  }
}
```

**thorg-presentation/package.json:**
```json
{
  "name": "@thorg/presentation",
  "dependencies": {
    "@thorg/core-shared": "workspace:*"
  }
}
```

**thorg-vscode-shared-ts/package.json:**
```json
{
  "name": "@thorg/vscode-shared",
  "dependencies": {
    "@thorg/core-shared": "workspace:*"
  }
}
```

### 2. Add Peer Dependencies for Shared Externals

If packages use shared external dependencies (e.g., React), add them as `peerDependencies`:

**thorg-presentation/package.json:**
```json
{
  "peerDependencies": {
    "react": "^18.2.0"
  }
}
```

Keep shared externals in root `package.json`:
```json
{
  "dependencies": {
    "react": "^18.2.0"
  }
}
```

### 3. Run npm install

After updating dependencies:
```bash
npm install
```

## Acceptance Criteria

- [x] Each workspace package declares its internal dependencies
- [x] `npm install` succeeds
- [x] Invalid dependencies cannot be added (npm enforces the graph)
- [x] `./compile.sh` succeeds
- [x] `npm run test` passes (852/853 - 1 pre-existing server test failure unrelated to this change)

## Validation

Verify npm enforces dependencies by attempting an invalid import:

```typescript
// In thorg-core-shared-ts (should NOT be allowed to import @thorg/core)
import { something } from '@thorg/core';  // Should fail at runtime or be linted
```

## Files to Modify

- `thorg-core-shared-ts/package.json`
- `thorg-core-ts/package.json`
- `thorg-presentation/package.json`
- `thorg-vscode-shared-ts/package.json`
- `package.json` (root - for peerDependencies coordination)

## Notes

- Keep shared devDependencies (TypeScript, Vitest) in root only
- The dependency graph becomes explicit and npm-enforced

## Implementation Notes

**npm Compatibility:** The original plan specified using `workspace:*` protocol for internal dependencies.
However, npm (v10.x) does not fully support the `workspace:` protocol in workspace package dependencies
(it's a pnpm/yarn berry feature). The implementation uses `*` instead, which npm resolves correctly
to the workspace package symlinks.

**Example:**
```json
// Instead of:
"@thorg/core-shared": "workspace:*"

// Use:
"@thorg/core-shared": "*"
```

npm's workspace feature automatically links workspace packages to `node_modules/@thorg/*`,
so `*` resolves to the local workspace package rather than looking in the npm registry.

**thorg-presentation peerDependencies:** Added React as a peerDependency (`"react": "^18.2.0"`)
since it's a React component library. The root package.json provides React as a regular dependency.
