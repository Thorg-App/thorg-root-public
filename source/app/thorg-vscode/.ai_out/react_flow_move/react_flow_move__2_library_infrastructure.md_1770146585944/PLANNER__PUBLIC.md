# PLANNER Public Communication - Phase 2: Library Infrastructure

## Status: READY FOR IMPLEMENTATION

## Summary

Created detailed implementation plan for `thorg-react-flow` library infrastructure at `libs/ui/thorg-react-flow/`.

## Revision History

### Revision 2 (Incorporated Review Feedback)
Incorporated feedback from PLAN_REVIEWER. Changes made:

1. **Added `optimizeDeps.include` to vite.config.ts (Phase 2.4)**
   - `@thorg/core-data-only` is CJS (extends `tsconfig.base.json` with `"module": "CommonJS"`)
   - Without this, Vite serves CJS modules directly causing ESM import errors
   - Follows pattern from `thorg-wysiwyg-editor-ts`

2. **Added `@testing-library/user-event` to devDependencies (Phase 2.2)**
   - Version: `^14.7.0`
   - For consistency with `thorg-react-primitives`
   - Enables user interaction testing in future phases

3. **Added Technical Considerations section** documenting the CJS to ESM conversion rationale

## Key Decisions

### 1. Package Naming
- Using `thorg_thorg-react-flow` (matches `thorg_thorg-wysiwyg-editor-ts` and `thorg_thorg-react-primitives` patterns)

### 2. Template Selection
- **Primary template**: `thorg-react-primitives` (simpler, cleaner pattern)
- **Gradle integration**: From `thorg-wysiwyg-editor-ts` (npm install task pattern)

### 3. No Separate Gradle Wrapper
- Unlike `thorg-wysiwyg-editor-ts`, this library does NOT need its own `build.gradle.kts` or gradle wrapper
- Rationale: Root `build.gradle.kts` npm install task is sufficient
- Benefit: Simpler library structure, less maintenance overhead

### 4. Vite Configuration
- Includes React alias resolution (critical for preventing duplicate React instances)
- Uses happy-dom for tests (ESM compatible, faster than jsdom)

### 5. Directory Structure
- Created all directories from high-level plan (components, edge, layout, poc, e2e)
- Stub `src/index.ts` exports empty object (allows compilation verification)

## Dependencies Specified

```json
{
  "@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts",
  "@xyflow/react": "^12.0.0",
  "@dagrejs/dagre": "^1.0.0",
  "react": "^19.2.0",
  "react-dom": "^19.2.0"
}
```

## Build Integration

The plan includes updates to root `build.gradle.kts`:
1. New `npmInstallReactFlowLib` task
2. Task ordering: runs after root `npmInstall` (due to file: dependency)
3. Added to `prepareBuild` dependencies
4. IDEA module configuration (sourceDirs, excludeDirs)

## Verification Criteria

1. `npm install` succeeds in library directory
2. `npm run lint` passes
3. `npm run test:unit:run` passes
4. `npm run build` completes
5. `./gradlew npmInstallReactFlowLib` succeeds

## Concerns / Notes for Implementor

### Ready for Implementation
- All patterns are well-established from existing libraries
- File contents are fully specified in plan
- No ambiguous decisions
- Review feedback has been incorporated

### Future Phase Considerations
- `index.html` for dev server NOT created in Phase 2 (add in Phase 4 for POC)
- Playwright tests directory created but empty (future work)

## Files Summary

**9 files to create**, **1 file to modify** (root build.gradle.kts)

See `PLAN.md` for complete file contents and implementation steps.
