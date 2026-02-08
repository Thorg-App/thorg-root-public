# Plan Review -- Private Notes

## Verification Steps Performed

1. Read `ThorgMarkdownEditor.tsx` (244 lines) -- confirmed all line references in the plan are accurate
2. Read existing test file `ThorgMarkdownEditor.test.tsx` (83 lines) -- confirmed no `rerender` usage exists
3. Verified `@milkdown/prose/model` re-exports `prosemirror-model` (`model.d.ts` line 1: `export * from 'prosemirror-model'`)
4. Verified `Slice` is exported from `prosemirror-model` (`prosemirror-model/src/replace.ts` line 24: `export class Slice`)
5. Verified `parserCtx` is exported from `@milkdown/core` (defined in `core/src/internal-plugin/parser.ts` line 20, re-exported through barrel files)
6. Verified `editorViewCtx` is exported from `@milkdown/core` (defined in `core/src/internal-plugin/atoms.ts` line 22, re-exported through barrel files)
7. Read actual `replaceAll` source (lines 15-31 of `utils/src/macro/replace-all.ts`) -- confirmed plan's replication is exact
8. Confirmed `getMarkdown` appears only on lines 6 (import) and 171 (usage) -- safe to remove entirely
9. Confirmed test environment is `happy-dom` (vite.config.ts line 18), NOT jsdom
10. Confirmed no Playwright config exists in project (no match in package.json, no config files)
11. Confirmed `@milkdown/prose/model` import path is already used in the codebase (`mermaidNavigationPlugin.ts` imports `ResolvedPos` from it)

## Risk Assessment

### Low Risk Items
- The `doc.eq()` approach is sound and well-understood in ProseMirror
- Import paths are all verified against actual node_modules
- The `replaceAll` internals replication is exact

### Medium Risk Items
- `rerender` tests with Milkdown in `happy-dom` -- untested territory in this codebase. Milkdown uses ProseMirror which relies on DOM APIs. `happy-dom` may not implement all needed APIs. Existing tests only prove initial render works. The implementor should be prepared to fall back to a simpler test approach.

### Non-Issues I Considered
- Whether `doc.eq()` could give false positives (semantically different content comparing as equal) -- impossible, as `eq()` is a structural deep comparison
- Whether the `queueMicrotask` pattern for `isProgrammaticUpdate` reset is correct -- yes, this matches the existing pattern and the Milkdown listener fires synchronously during dispatch
- Whether removing `replaceAll` import could break anything -- no, it is only used on line 175 which is being replaced

## Questions I Answered (from the task prompt)

1. **Is the `Slice` import path `@milkdown/prose/model` correct?** YES -- verified via `model.d.ts` and `prosemirror-model` source.

2. **Is the test strategy adequate?** MOSTLY -- the test cases are correct but the rerender approach is unproven in this codebase. Recommended a fallback strategy.

3. **Are there DRY or SRP violations?** NO -- single responsibility is maintained. The `useEffect` has one job: sync external markdown into the editor when it meaningfully differs.

4. **Is the `isProgrammaticUpdate` flag handling correct?** YES -- the new placement (inside the action, only before dispatch) is strictly better than the old placement, and the `queueMicrotask` reset pattern is preserved.

5. **Should we keep `getMarkdown` import?** NO -- it is only used in the code being replaced. Remove it.

## Decision Rationale

Approved with minor revisions because:
- The plan is technically correct and well-scoped
- The only concerns are about test strategy feasibility (medium risk, with clear fallback path) and Playwright setup (process question, not technical issue)
- No architectural issues, no DRY/SRP violations, no unnecessary complexity
- The plan follows Pareto: minimal change for maximum flicker elimination
