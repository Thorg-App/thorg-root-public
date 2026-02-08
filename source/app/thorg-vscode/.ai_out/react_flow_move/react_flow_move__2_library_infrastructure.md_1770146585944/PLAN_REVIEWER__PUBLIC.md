# Plan Review: Phase 2 - Library Infrastructure

## Executive Summary

The plan is well-structured and closely follows existing patterns from `thorg-react-primitives` and `thorg-wysiwyg-editor-ts`. The configurations are correct and complete. There is one **minor consistency concern** regarding IDEA configuration entries - `thorg-react-primitives` does NOT have entries in `build.gradle.kts`, yet the plan adds them for `thorg-react-flow`. This inconsistency should be clarified but is not a blocker.

## Review by Section

### Completeness - Good

| Requirement | Status | Notes |
|-------------|--------|-------|
| Directory structure at `libs/ui/thorg-react-flow/` | Present | All directories listed |
| package.json | Present | Complete with correct dependencies |
| tsconfig files (json, app, node) | Present | Matches `thorg-react-primitives` exactly |
| vite.config.ts | Present | Includes React alias resolution (important) |
| eslint.config.js | Present | Identical to `thorg-react-primitives` |
| .gitignore | Present | Complete |
| Gradle npm install task | Present | Follows `npmInstallEditorLib` pattern |
| IDEA config updates | Present | Adds sourceDirs and excludeDirs |
| Stub source files | Present | index.ts and test/setup.ts |

### Correctness - Good (with minor concerns)

**package.json** - Correct
- Name pattern `thorg_thorg-react-flow` matches existing convention
- Dependencies correct: `@xyflow/react`, `@dagrejs/dagre`, `react`, `react-dom`
- File dependency `@thorg/core-data-only` path is correct: `file:../../core-shared/thorg-core-data-only-ts`
- DevDependencies match `thorg-react-primitives` versions

**vite.config.ts** - Correct
- React alias resolution included (critical for hooks to work with file: dependencies)
- Uses `vitest/config` import correctly
- happy-dom environment for ESM compatibility

**CONCERN**: Plan's vite.config.ts does NOT include `optimizeDeps` for `@thorg/core-data-only`. The wysiwyg-editor includes this for `@asgard/core-shared`. This may be needed if `core-data-only` is CJS.

**Recommendation**: Verify if `thorg-core-data-only-ts` exports ESM or CJS. If CJS, add:
```typescript
optimizeDeps: {
  include: ['@thorg/core-data-only'],
},
```

**tsconfig files** - Correct
- Matches `thorg-react-primitives` exactly
- No changes needed

**eslint.config.js** - Correct
- Identical to `thorg-react-primitives`
- `n/no-sync` rule enforces browser-only code

**Gradle build.gradle.kts changes** - Mostly Correct

Task definition is correct:
```kotlin
val npmInstallReactFlowLib = tasks.register<Exec>("npmInstallReactFlowLib") {
    // ...
    mustRunAfter(npmInstall)  // Correct ordering
}
```

**INCONSISTENCY**: The plan adds IDEA module configuration entries for `thorg-react-flow`, but `thorg-react-primitives` does NOT have any entries in `build.gradle.kts`. This creates an inconsistency in how UI libraries are handled.

Looking at current state:
- `thorg-wysiwyg-editor-ts`: HAS entries in excludeDirs and sourceDirs
- `thorg-react-primitives`: NO entries in build.gradle.kts

The plan should either:
1. Follow `thorg-react-primitives` pattern (no IDEA entries) - simpler
2. Add entries AND also add the missing `thorg-react-primitives` entries - consistent

This is a **minor concern** - having the entries is fine and arguably better for IDE integration.

### Consistency - Good

| Pattern | thorg-react-primitives | thorg-wysiwyg-editor-ts | Plan |
|---------|------------------------|-------------------------|------|
| package.json exports | Matches | Matches | Matches |
| tsconfig structure | Matches | Matches | Matches |
| vite React aliases | NOT present | Present | Present |
| Gradle npm task | NOT present | Present | Present |
| IDEA config | NOT present | Present | Present |

The plan follows `thorg-wysiwyg-editor-ts` for Gradle/IDEA integration (which makes sense given it also has file: dependencies) and `thorg-react-primitives` for everything else.

### Build Integration - Correct

- Task dependency: `mustRunAfter(npmInstall)` ensures root workspace deps install first
- `prepareBuild` dependency added
- Follows existing `npmInstallEditorLib` pattern exactly

### Testing / Acceptance Criteria - Good

The six acceptance criteria are appropriate:
1. npm install succeeds
2. npm run lint passes
3. npm run test:unit:run passes
4. npm run build completes
5. ./gradlew npmInstallReactFlowLib succeeds
6. IDEA recognizes source directory

The smoke test is a reasonable addition to verify the setup.

## Critical Issues (BLOCKERS)

None.

## Major Concerns

**1. Missing `optimizeDeps` for CJS compatibility** - CONFIRMED ISSUE

- **Concern**: `thorg-wysiwyg-editor-ts` includes `optimizeDeps.include` for its file:-linked CJS dependency. The plan needs this for `@thorg/core-data-only`.
- **Verified**: `thorg-core-data-only-ts` extends `tsconfig.base.json` which has `"module": "CommonJS"`. It IS a CJS package.
- **Why**: Without this, Vite may serve the CJS module directly via `/@fs/` without ESM conversion, causing "does not provide an export named" errors.
- **Required Fix**: Add to vite.config.ts:
```typescript
optimizeDeps: {
  include: ['@thorg/core-data-only'],
},
```

**2. IDEA config inconsistency with thorg-react-primitives**

- **Concern**: `thorg-react-primitives` has no entries in `build.gradle.kts`, but plan adds them for the new library.
- **Why**: Creates inconsistency in how UI libraries are configured.
- **Suggestion**: Either omit IDEA config entries (follow primitives pattern) OR add missing entries for `thorg-react-primitives` as well. I lean toward keeping the entries as planned - better IDE integration.

## Simplification Opportunities (PARETO)

**1. Directory creation phase could be combined**

The plan lists 9 separate directory creation steps. In implementation, this is just:
```bash
mkdir -p libs/ui/thorg-react-flow/src/{test,components/ReactFlowContainer,components/EdgePatterns,edge,layout,poc} libs/ui/thorg-react-flow/e2e
```

This is a minor implementation detail, not a plan issue.

**2. Consider deferring empty directories**

Creating empty directories like `src/components/ReactFlowContainer/` and `src/edge/` in Phase 2 when they won't have content until Phase 3+ adds cognitive overhead. However, showing the full structure helps with planning, so this is acceptable.

## Minor Suggestions

1. **Missing `@testing-library/user-event`**: `thorg-react-primitives` has this devDependency but the plan doesn't include it. Consider adding for consistency and future component testing.

2. **CLAUDE.md for new library**: Consider adding a CLAUDE.md file to the new library (similar to `thorg-react-primitives/CLAUDE.md`) to document its purpose and development workflow. This could be deferred to Phase 3.

3. **playwright.config.ts**: The plan doesn't include this file, but `thorg-react-primitives` has it. Consider adding for E2E test consistency, or explicitly note it's deferred.

## Strengths

1. **Excellent pattern matching**: The plan correctly identifies and follows patterns from both reference libraries, combining the best of each.

2. **Critical detail included**: React alias resolution in vite.config.ts is critical and correctly included with clear explanation of why.

3. **Clear verification criteria**: Each phase has explicit verification commands.

4. **Gradle integration correct**: The npm install task follows the exact pattern of `npmInstallEditorLib`, including correct task ordering with `mustRunAfter`.

5. **Well-structured phases**: The implementation phases are logical and incremental.

6. **Technical considerations section**: Explains key decisions (React deduplication, no Gradle wrapper, build order).

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Summary**: The plan is solid and can proceed. The implementor MUST:
1. Add `optimizeDeps.include: ['@thorg/core-data-only']` to vite.config.ts (verified: it's CJS)
2. Add `@testing-library/user-event` to devDependencies for consistency
3. The IDEA config inconsistency is acceptable as-is (having entries is better than not)

The plan demonstrates thorough research of existing patterns and makes sensible decisions throughout.
