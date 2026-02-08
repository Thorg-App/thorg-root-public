# Consolidated Code Review: HTML Support Feature

**Branch:** `html-support-feature`
**Base Commit:** `98b131bc931eff0af9a0332b44d1137833fcb149` (main)
**Review Date:** 2026-01-25

---

## Overall Verdict: READY_FOR_PROD

All five reviewers passed the feature with minor recommendations. No blocking issues identified.

| Reviewer | Assessment |
|----------|------------|
| Architecture Adherence | APPROVED |
| Code Quality | PASS |
| Test Coverage | PASS |
| DRY | PASS |
| UI Specialist | PASS |

---

## Summary

This feature adds support for inline HTML elements (`<img>`, `<br>`, `<mark>`, `<ins>`, `<u>`, `<kbd>`, `<sub>`, `<sup>`) to the Milkdown-based WYSIWYG editor. The implementation uses a **"surgical" approach** with dedicated handlers for specific elements rather than generic HTML passthrough.

**Key Strengths:**
- Security by design: only implemented elements are parsed (no generic HTML passthrough)
- Clean plugin architecture with proper separation of concerns
- Comprehensive test coverage with BDD-style tests
- Excellent documentation in `/src/plugins/html-elements/CLAUDE.md`
- Correct solution for commonmark plugin ordering issue

---

## CRITICAL Issues

**None identified.**

---

## IMPORTANT Issues (Should Fix)

### 1. Remove Deprecated Export

**Files:** `src/plugins/html-elements/index.ts` (lines 104-111)

The `htmlElementsPlugin` export is marked `@deprecated` but this is new code with no backward compatibility requirement.

Per CLAUDE.md: "Avoid @Deprecated usage. Refactor directly."

**Action:** Remove the deprecated export entirely.

```diff
- /**
-  * @deprecated Use `htmlElementsRemarkPlugins` and `htmlElementsSchemaPlugins` separately.
-  */
- export const htmlElementsPlugin: MilkdownPlugin[] = [
-   ...htmlElementsRemarkPlugins,
-   ...htmlElementsSchemaPlugins,
- ];
```

**Reviewers flagging:** Architecture, Code Quality, UI Specialist

---

### 2. Remove Unused Parameter

**File:** `src/plugins/html-elements/marks/insertMark.ts` (line 49)

```typescript
runner: (state, mark, node) => {  // 'node' is unused
```

**Action:** Remove the unused `node` parameter for consistency with other mark implementations.

**Reviewers flagging:** Code Quality, UI Specialist

---

## OPTIONAL Suggestions

### 1. Mark Schema Factory Function (Reviewer Disagreement)

**Code Quality Reviewer** suggests creating a factory function to DRY up the five mark schema files.

**DRY Reviewer** disagrees, stating this is **not a DRY violation** because:
- Each schema represents different semantic knowledge
- They will evolve independently (change to `<kbd>` won't affect `<sub>`)
- A factory function adds indirection without clear benefit

**Recommendation:** Accept as-is. The current explicit approach is maintainable. Revisit if more marks are added.

---

### 2. Plugin Ordering Fragility

**Issue:** The split between `htmlElementsRemarkPlugins` (before commonmark) and `htmlElementsSchemaPlugins` (after commonmark) creates hidden coupling that could be broken by future maintainers.

**Current Mitigation:** Well-documented in CLAUDE.md with data flow diagrams.

**Optional Enhancement:** Consider dev-mode runtime assertion if plugins detected in wrong order.

**Recommendation:** Accept documentation-only approach for now.

---

### 3. Missing Round-Trip Serialization Tests

**Issue:** Integration tests verify DOM rendering but not full round-trip (parse → edit → serialize).

**Current Mitigation:** Documented as deferred to Playwright tests.

**Action:** Ensure Playwright tests exist for:
- `<br>` preserving as `<br>` (not markdown hard break)
- `<img>` with dimensions preserving as HTML
- Mark elements preserving through edit cycles

---

### 4. Test Code Duplication

The five mark test files have similar structure. **DRY Reviewer** notes this is acceptable for test isolation. Consider extracting shared utilities only if more marks are added.

---

### 5. HtmlTestPage/DevBootstrapApp Similarity

These dev components share similar sync logic. Acceptable for dev-only code. Consider extracting a shared `TwoColumnEditorLayout` component only if more test pages are added.

---

## Architecture Highlights

1. **UI Layer Boundary:** Maintained - no VSCode or server dependencies
2. **Plugin Structure:** Follows existing patterns (wiki-link, mermaid)
3. **Component Interface:** `ThorgEditorProps` contract unchanged
4. **Security:** Allowlist approach with `escapeHtmlAttr` for attributes
5. **Data Flow:** Correct `Markdown → MDAST → ProseMirror → DOM → Markdown`

---

## Test Coverage Summary

| Module | Test Coverage |
|--------|--------------|
| `htmlParseUtils.ts` | Excellent (186 lines) |
| `remarkHtmlImg.ts` | Excellent (179 lines) |
| `remarkHtmlBr.ts` | Excellent (186 lines) |
| `remarkHtmlMarks.ts` | Excellent (355 lines) |
| Mark schemas (5 files) | Good (~190 lines each) |
| Integration tests | Good (364 lines) |

---

## Files Changed

- `src/plugins/html-elements/` - New plugin directory
- `src/components/ThorgMarkdownEditor.tsx` - Plugin integration with correct ordering
- `src/dev/HtmlTestPage.tsx` - Dev test page
- `src/App.tsx` - Navigation to test page

---

## Action Items

| Priority | Action | Owner |
|----------|--------|-------|
| IMPORTANT | Remove deprecated `htmlElementsPlugin` export | Developer |
| IMPORTANT | Remove unused `node` parameter in `insertMark.ts` | Developer |
| OPTIONAL | Add Playwright round-trip tests | Developer |

---

*Review consolidated from: Architecture Adherence, Code Quality, Test Coverage, DRY, UI Specialist reviewers*
