# Plan Review: Create thorg-ui-test-tools Library

## Executive Summary

The plan is well-structured, technically sound, and appropriately scoped for eliminating DRY violations. The phased approach with clear verification steps demonstrates thoughtful planning. Minor clarifications needed on file counts and one technical consideration about the tsconfig template choice, but these are not blockers.

## Critical Issues (BLOCKERS)

None identified. The plan addresses a legitimate DRY violation and proposes an appropriately simple solution.

## Major Concerns

**1. tsconfig.app.json template choice**

- **Concern:** The plan states to "copy from thorg-react-primitives" but that template includes `"jsx": "react-jsx"` and `"types": ["vite/client"]` which are unnecessary for a non-React, non-Vite library.
- **Why:** Including unnecessary configuration adds confusion and violates KISS. While not technically breaking, it creates cognitive overhead for future maintainers.
- **Suggestion:** Create a minimal tsconfig.app.json without JSX or Vite-specific settings. Example:
  ```json
  {
    "compilerOptions": {
      "tsBuildInfoFile": "./node_modules/.tmp/tsconfig.app.tsbuildinfo",
      "target": "ES2022",
      "lib": ["ES2022"],
      "module": "ESNext",
      "skipLibCheck": true,
      "moduleResolution": "bundler",
      "allowImportingTsExtensions": true,
      "verbatimModuleSyntax": true,
      "moduleDetection": "force",
      "noEmit": true,
      "strict": true,
      "noUnusedLocals": true,
      "noUnusedParameters": true
    },
    "include": ["src"]
  }
  ```

**2. Consumer file count discrepancy**

- **Concern:** Plan states "22 consumer files" but my grep analysis shows:
  - thorg-presentation: 18 files importing mockThemes
  - thorg-react-flow: 3 files importing mockThemes
  - Total: 21 consumer files (plus 2 source files to delete)
- **Why:** Accurate counts matter for verification; discrepancies create confusion.
- **Suggestion:** Re-verify the exact count during implementation. The discrepancy is minor but worth noting.

## Simplification Opportunities (PARETO)

**1. tsconfig.node.json may be unnecessary**

- **Current approach:** Create tsconfig.node.json for "build tooling"
- **Simpler alternative:** Since this library has no build step, scripts section, or tooling, tsconfig.node.json may be entirely unnecessary. The library is consumed via direct TS imports.
- **Value:** One less file to create/maintain if not needed.
- **Recommendation:** Verify if thorg-react-primitives actually uses its tsconfig.node.json. If not needed, omit it.

**2. Storybook directory cleanup could be deferred**

- **Current approach:** Plan to delete `test-utils/storybook/` directory if empty
- **Simpler alternative:** Keep the directory structure; it may be useful for future test utilities
- **Value:** Avoids premature optimization; directory can be cleaned up later if truly unused
- **Recommendation:** Delete the files but leave the empty directory deletion as optional/later cleanup.

## Minor Suggestions

1. **CLAUDE.md content:** The plan mentions "Usage examples" but for a library this simple (two exports), a usage example in the CLAUDE.md may be overkill. Consider keeping CLAUDE.md minimal.

2. **Layering diagram note:** The plan correctly notes devDependency edges should not be shown in the production diagram. The suggested approach of adding to `reactDependent` class for "future React capability" is reasonable, but consider whether this library truly needs to be purple-classified if it has no React dependency today. It could start as green and be reclassified if/when React is added.

3. **Import path comment:** The comment about `mockDarkTheme` in thorg-react-flow includes `mockLightTheme` but looking at the actual test files, they use different imports (some only `mockDarkTheme`, some only `mockLightTheme`). Ensure the import statements preserve only what each file actually needs.

## Strengths

1. **Clear phased approach:** Five well-defined phases with dependencies explicitly stated.

2. **Verification at each phase:** Each phase has clear success criteria, enabling incremental validation.

3. **Accurate dependency analysis:** Correctly identified the single dependency (`@thorg/core-data-only`) and consumer relationship.

4. **Follows existing conventions:** Package naming (`thorg_thorg-ui-test-tools`), location (`libs/ui/`), and structure match existing patterns.

5. **Appropriate scope:** The solution is proportional to the problem - no over-engineering, no under-engineering.

6. **devDependency classification:** Correctly identified this should be a devDependency for consumers since it's test-only code.

7. **Clean break approach:** No deprecation warnings, just a clean migration - aligns with codebase principles.

8. **Documentation plan included:** CLAUDE.md and diagram updates are part of the plan, not an afterthought.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Recommendation:** Proceed with implementation. Address the tsconfig.app.json template concern (do not blindly copy React/Vite configuration). The file count discrepancy is noted but not blocking - verify during implementation.

---

## Appendix: Verified Consumer Files

**thorg-presentation (18 files):**
1. `src/components/ReactFlow/container/ReactFlowContainer.stories.tsx`
2. `src/components/ReactFlow/poc/ReactFlowPoc.stories.tsx`
3. `src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.stories.tsx`
4. `src/components/QuickQueryView/QuickQueryResultRow/QuickQueryResultRow.stories.tsx`
5. `src/components/QuickQueryView/QuickQueryResultsList/QuickQueryResultsList.stories.tsx`
6. `src/components/QuickQueryView/QuickQueryView/QuickQueryView.stories.tsx`
7. `src/components/QuickSearchView/QuickSearchView.stories.tsx`
8. `src/components/QuickSearchView/QuickSearchView.test.tsx`
9. `src/components/common/Dropdown/Dropdown.stories.tsx`
10. `src/components/common/Dropdown/Dropdown.test.tsx`
11. `src/components/common/LayoutControl/LayoutControl.test.tsx`
12. `src/components/common/LayoutControl/LayoutControl.stories.tsx`
13. `src/components/QuickQueryView/QuickQueryNoteDescription/QuickQueryNoteDescription.stories.tsx`
14. `src/components/QuickQueryView/QuickQueryNoteTitle/QuickQueryNoteTitle.stories.tsx`
15. `src/components/QuickQueryView/QuickQueryNoteName/QuickQueryNoteName.stories.tsx`
16. `src/components/QuickQueryView/QuickQueryNoteNameWithVault/QuickQueryNoteNameWithVault.stories.tsx`
17. `src/components/QuickQueryView/QuickQueryNoteVault/QuickQueryNoteVault.stories.tsx`
18. `src/components/QuickQueryView/QuickQueryTextInput/QuickQueryTextInput.stories.tsx`

**thorg-react-flow (3 files):**
1. `src/components/EdgePatterns/EdgePatterns.test.tsx`
2. `src/edge/BaseEdgeStyleProviderL0.test.ts`
3. `src/edge/ComposedStyleProviderL1.test.ts`
