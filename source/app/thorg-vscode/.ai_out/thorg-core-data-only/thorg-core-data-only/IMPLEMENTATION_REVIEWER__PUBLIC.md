## Implementation Review: thorg-core-data-only-ts

### Overall Verdict: APPROVED with minor items

---

## Summary

Created a new `thorg-core-data-only-ts` library at `libs/core-shared/thorg-core-data-only-ts/` as a data-only layer below `thorg-core-shared-ts`. Moved the `NoteFrontmatter` interface into it and re-exported from `thorg-core-shared-ts` for backward compatibility. All configurations (workspaces, references, compile order, test scripts) are properly wired. Full compilation and all 372 core-shared unit tests pass.

---

## PASS Items

1. **Library structure**: Follows the exact same pattern as `asgard-core-shared-ts` (package.json, tsconfig.json, vitest configs). Clean and consistent.

2. **Compile order**: `compile` and `package` scripts correctly place `compile:core-data-only` after `compile:asgard-core-shared` and before `compile:core-shared`. This ensures the dependency is built before its consumer.

3. **Backward compatibility**: `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/index.ts` re-exports via `export * from '@thorg/core-data-only'`, so any existing consumer importing `NoteFrontmatter` from `@thorg/core-shared` continues to work.

4. **Root tsconfig.json**: Both `exclude` and `references` arrays properly include `thorg-core-data-only-ts`. The exclude prevents webpack from processing the library source directly.

5. **Root package.json workspaces**: `libs/core-shared/thorg-core-data-only-ts` is correctly added in alphabetical position between `asgard-core-shared-ts` and `thorg-core-shared-ts`.

6. **thorg-core-shared-ts dependency**: Both `package.json` (dependency on `@thorg/core-data-only`) and `tsconfig.json` (reference to `../thorg-core-data-only-ts`) are correctly updated.

7. **No dependencies in new library**: `thorg-core-data-only-ts/package.json` has zero dependencies, which is correct for a pure data-only library.

8. **Old file deletion**: `thorg-core-shared-ts/src/core/thorgClient/data/NoteFrontmatter.ts` confirmed deleted. No stale references found anywhere in the codebase.

9. **CLAUDE.md for new library**: Succinct, clear, and covers the data-only constraint well.

10. **Vitest configs**: Follow the exact same pattern as `asgard-core-shared-ts` with `passWithNoTests: true` for both unit and integration test configs.

11. **Test scripts**: All 4 test scripts added (`unittest:core-data-only`, `unittest:core-data-only:watch`, `integtest:core-data-only`, `test:core-data-only`) and integrated into `test_WithoutVSC_WithoutLoad`.

12. **Barrel exports**: Clean chain: `src/index.ts` -> `src/data/index.ts` -> `src/data/note/index.ts` -> `NoteFrontmatter.ts`.

13. **Full compilation**: `npm run compile` passes successfully including webpack bundling for both extension and webview targets.

---

## CRITICAL Issues

None.

---

## IMPORTANT Issues

None.

---

## Suggestions

### S1: Project-level CLAUDE.md not updated with new library (MINOR)

The `ai_input/memory/auto_load/0_project_overview.md` file (which generates the project-level `CLAUDE.md`) does not mention `thorg-core-data-only-ts` in the architecture layering section. Future AI agents working on this codebase will not know about this library unless they discover it themselves.

**Suggestion**: Add an entry between `thorg-core-shared-ts` and `asgard-core-shared-ts`:
```markdown
- **thorg-core-data-only-ts** - DATA-ONLY library: interfaces, types, and data classes only.
    - No logic, no functions, no side effects.
    - Allows UI libraries to depend on data structures without pulling in logic dependencies.
    - Has NO external dependencies.
```

Then regenerate CLAUDE.md via `claude_md.generate.all_thorg`.

### S2: thorg-core-shared-ts CLAUDE.md not updated (MINOR)

The `thorg-core-shared-ts/CLAUDE.md` does not mention the new dependency on `@thorg/core-data-only`. This would be useful for maintainers.

### S3: Root package.json dependency on @thorg/core-data-only (OBSERVATION)

The root `package.json` lists `@thorg/core-data-only` as a direct dependency (line 635). This is fine for workspace resolution, but it means the root VSCode extension directly depends on it. Since `thorg-core-shared-ts` already re-exports everything, the root dependency may be unnecessary. However, this follows the same pattern as other workspace packages so it is consistent. No action needed.

---

## Documentation Updates Needed

1. `ai_input/memory/auto_load/0_project_overview.md` -- Add `thorg-core-data-only-ts` to the architecture layering (then regenerate CLAUDE.md).
2. `libs/core-shared/thorg-core-shared-ts/CLAUDE.md` -- Mention dependency on `@thorg/core-data-only`.
