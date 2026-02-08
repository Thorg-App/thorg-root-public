# Plan Review - Private Notes

## Review Process

### Files Examined

1. **Plan:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/.ai_out/asgard-core-shared-ts/new-lib-asgard-core-adjust-claude-md-as-well/PLANNER__PUBLIC.md`

2. **Existing patterns:**
   - `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/thorg-core-shared-ts/package.json` - No scripts, uses `"*"` for deps
   - `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/thorg-core-ts/package.json` - No scripts, uses `"*"` for deps
   - `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/thorg-core-shared-ts/tsconfig.json` - Has paths, references test-tools
   - `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/package.json` - Root, uses `"workspace:*"` for deps
   - `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/tsconfig.json` - Root tsconfig
   - `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/tsconfig.base.json` - Base config
   - `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/thorg-core-shared-ts/vitest.unittest.config.mts` - Has resolve.alias
   - `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/thorg-core-ts/vitest.unittest.config.mts` - Has resolve.alias and ssr config

### Key Findings

#### Workspace Dependency Syntax Discovery

Initial concern about `workspace:*` vs `*` syntax led to confusion. Upon careful inspection:

- **Root package.json** uses `"workspace:*"` syntax (npm workspaces with explicit protocol)
- **Sub-package package.json files** use `"*"` syntax

The plan correctly uses both patterns in the appropriate contexts:
- Phase 2 (root): `"workspace:*"`
- Phase 3 (sub-package): `"*"`

This is consistent with the existing codebase.

#### Scripts in Sub-Packages

Critical discovery: existing sub-packages do NOT have scripts sections. The plan incorrectly includes scripts in the new package.json. This should be flagged as an important fix.

Pattern from existing:
```json
// thorg-core-shared-ts/package.json
{
  "name": "@thorg/core-shared",
  "version": "0.0.1",
  "private": true,
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {...},
  "dependencies": {...}
}
```

No scripts, clean, all build orchestration at root level.

#### Vitest Config Patterns

Existing configs have `resolve.alias` for module resolution during tests. However, since `asgard-core-shared-ts` has no dependencies initially, the simpler config should work. This can be addressed if/when dependencies are added.

### Questions Not Raised (Intentionally)

1. **Future migration of asgard code** - The plan correctly defers this to a separate task.

2. **ESLint browser-safety rules** - The plan mentions considering this but doesn't require it for MVP. Good PARETO thinking.

3. **Test coverage thresholds** - Not needed for an initial empty library.

### Confidence Level

High confidence in the review. The plan is solid with one substantive fix needed (scripts section).

### Time Estimate

Original plan estimate: 30-60 minutes
Post-review estimate: 30-45 minutes (simpler with scripts removal)

### Implementation Notes for Executor

1. The package name decision has been confirmed as `@asgard/core-shared` per the task context.

2. Pay attention to the exact ordering in the root compile script - asgard must come BEFORE core-shared.

3. The CLAUDE.md update path is correct: `ai_input/memory/auto_load/0_project_overview.md`

4. Verify the CLAUDE.md regeneration command works - may need to check `./CLAUDE.generate.sh` or similar.
