# Plan Review: Fix WYSIWYG Editor Flicker on External Markdown Sync

## Executive Summary

The plan is technically sound, well-scoped, and correctly applies the Pareto principle. The proposed `doc.eq()` guard is the right approach: minimal code change (~10 lines), no new dependencies, and it eliminates the root cause rather than patching symptoms. There are no blocking issues. I recommend minor corrections to the import removal decision and a pragmatic adjustment to the testing strategy.

**Verdict: APPROVED WITH MINOR REVISIONS**

---

## Critical Issues (BLOCKERS)

None.

---

## Major Concerns

### 1. Test Strategy Feasibility in `happy-dom`

- **Concern**: The plan proposes `rerender`-based tests that assert `onUserEdit` is NOT called when semantically-equivalent `inMarkdown` arrives. This requires Milkdown to fully initialize in `happy-dom`, remain functional after a React `rerender`, and correctly process the `useEffect` dependency chain. While existing tests prove initial render works in `happy-dom`, there are zero existing tests that use `rerender` on this component.

- **Why it matters**: If the `rerender` + Milkdown lifecycle does not cooperate in `happy-dom` (e.g., the editor is recreated on rerender due to `MilkdownProvider` remounting, or `getEditor()` returns null after rerender), the tests will be flaky or outright broken, burning implementation time.

- **Suggestion**: The implementor should:
  1. First verify that a simple rerender test works (render, wait for editor ready, rerender with different content, verify content updates). If this works, proceed with the planned tests.
  2. If rerender does not work cleanly with Milkdown in `happy-dom`, fall back to testing the `doc.eq()` guard logic directly by extracting the comparison logic into a standalone pure function and testing that instead. The integration behavior (editor does/does not flicker) would then be verified via Playwright or manual dev-bootstrap testing.
  3. Do NOT spend excessive time making `rerender` tests work if Milkdown fights the approach. The `doc.eq()` guard is a well-understood ProseMirror primitive -- the risk is in the Milkdown integration, not in the comparison logic.

### 2. Playwright Phase is Underspecified

- **Concern**: The CLAUDE.md mandates "You MUST use Playwright when making UI related changes." The plan acknowledges no Playwright config exists and defers the decision to the implementor. This is a gap -- the plan should take a clear position.

- **Why it matters**: The implementor may skip Playwright entirely, violating the project's testing mandate. Or they may spend significant time setting up Playwright infrastructure for a single test.

- **Suggestion**: Take a pragmatic Pareto position: use the dev bootstrap (`npm run dev`) with Playwright's browser automation to navigate to `localhost:5173`, interact with the VSCode emulator panel, and take screenshots. This is lightweight (no complex config needed -- `npx playwright test` with a single test file). If Playwright infrastructure setup is too heavy, document a manual verification procedure with screenshots and create a follow-up task for Playwright setup. The implementor should discuss this with the user before proceeding.

---

## Suggestions (Non-Blocking)

### S1. Remove BOTH `getMarkdown` and `replaceAll` from imports -- be definitive

The plan hedges on `getMarkdown` ("The implementor should verify this and remove the import if confirmed"). I verified: `getMarkdown` is used exactly twice in the file -- once on the import line (line 6) and once on line 171. Line 171 is inside the `useEffect` being replaced. After the change, neither `getMarkdown` nor `replaceAll` is used anywhere in the file.

**Recommendation**: The plan should state definitively: remove the entire `import { replaceAll, getMarkdown } from '@milkdown/utils';` line. No ambiguity for the implementor.

### S2. Minor factual correction: test environment is `happy-dom`, not `jsdom`

The plan states on line 175: "These tests run in `happy-dom` which provides a DOM implementation." This is correct in the plan text, but earlier references in testing strategy docs may mention `jsdom`. The `vite.config.ts` confirms `environment: 'happy-dom'`. No action needed in the plan, but the implementor should be aware.

### S3. Comment density in the new `useEffect`

The plan includes detailed comments in the replacement code (e.g., explaining what `doc.eq()` compares). The existing codebase has moderate commenting. I recommend keeping the top-level comment explaining the "why" (parse-compare-to-avoid-flicker), but removing the `doc.eq()` internals explanation. The code is self-documenting with good naming. The "why" comment about whitespace normalization is valuable.

Suggested comment style:
```typescript
// Parse incoming markdown and compare at the document level to avoid
// unnecessary DOM rebuilds from whitespace-only differences.
editor.action((ctx) => {
  // ...
  if (view.state.doc.eq(newDoc)) return;
  // ...
});
```

### S4. `isProgrammaticUpdate` flag placement -- the plan's analysis is correct

The plan notes the flag is now only set when a dispatch actually happens, which is more correct. The old code already had the early return before the flag set, so behavior was correct before too. The new placement is strictly better. No action needed.

---

## Simplification Opportunities (PARETO)

The plan is already Pareto-optimal. The approach replaces ~12 lines with ~15 lines, adds zero dependencies, and the new code is a strict superset of the old logic with an added `doc.eq()` guard. No further simplification is apparent.

One micro-optimization: the plan could extract the inline `editor.action()` body into a named function for readability, but given the small size, this would be over-engineering.

---

## Strengths

1. **Correctly identifies and addresses root cause**: The plan does not paper over the flicker with debouncing or timers. It addresses the structural issue (string comparison is unreliable, `doc.eq()` is reliable).

2. **Single-file production change**: Only `ThorgMarkdownEditor.tsx` changes. Minimal blast radius.

3. **Exact replication of `replaceAll` internals**: The plan's proposed `state.tr.replace(0, state.doc.content.size, new Slice(newDoc.content, 0, 0))` is a character-for-character match with the actual `replaceAll` source in `@milkdown/utils/src/macro/replace-all.ts`. No behavioral divergence.

4. **Import paths verified**: `@milkdown/prose/model` is already used in this codebase (in `mermaidNavigationPlugin.ts` for `ResolvedPos`). `parserCtx` and `editorViewCtx` are exported from `@milkdown/core/src/internal-plugin/parser.ts` and `@milkdown/core/src/internal-plugin/atoms.ts` respectively, and re-exported via the core barrel file.

5. **Edge cases handled**: `parser()` returning `null`, empty documents, custom node attrs with primitive values -- all addressed.

6. **Research is thorough**: Source-verified claims from `node_modules`, not just documentation. The `preMatch` reference-identity insight is particularly valuable for understanding why ProseMirror does not gracefully handle identical `replaceAll`.

---

## Verified Technical Claims

| Claim | Verified? | Evidence |
|-------|-----------|---------|
| `Slice` importable from `@milkdown/prose/model` | YES | `model.d.ts` re-exports `prosemirror-model`; `Slice` class is exported from `prosemirror-model/src/replace.ts` |
| `parserCtx` exported from `@milkdown/core` | YES | Defined in `core/src/internal-plugin/parser.ts`, re-exported via `internal-plugin/index.ts` -> `core/src/index.ts` |
| `editorViewCtx` exported from `@milkdown/core` | YES | Defined in `core/src/internal-plugin/atoms.ts`, re-exported via same chain |
| `replaceAll` internals match plan's code | YES | `utils/src/macro/replace-all.ts` lines 22-30 match exactly |
| `getMarkdown` only used in the replaced `useEffect` | YES | Only appears on lines 6 (import) and 171 (usage) |
| Test environment is `happy-dom` | YES | `vite.config.ts` line 18: `environment: 'happy-dom'` |
| No existing Playwright config | YES | No `playwright` references in `package.json`; no config files found |

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions (Minor)

1. **Be definitive about removing both imports**: Remove the entire `import { replaceAll, getMarkdown } from '@milkdown/utils';` line. No hedging.

2. **Add a fallback test strategy**: If `rerender` + Milkdown in `happy-dom` does not work cleanly, the implementor should extract the comparison logic or test via Playwright rather than spending excessive time debugging test infrastructure.

3. **Take a position on Playwright**: Recommend the lightweight approach (use dev bootstrap with Playwright browser automation) or explicitly defer to a follow-up task. Do not leave it entirely to the implementor.

These are all minor and can be addressed during implementation without re-planning.
