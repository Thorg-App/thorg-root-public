# Architecture Adherence Review: HTML Elements Support

**Branch**: `html-support-feature`
**Reviewer**: ARCHITECTURE_ADHERENCE_REVIEWER
**Date**: 2026-01-25

---

## Summary

This feature adds support for inline HTML elements (`<img>`, `<br>`, `<mark>`, `<ins>`, `<u>`, `<kbd>`, `<sub>`, `<sup>`) to the Milkdown-based WYSIWYG editor. The implementation follows a "surgical" approach - creating dedicated handlers for specific elements rather than generic HTML passthrough.

---

## Strengths

### Well-Structured Plugin Organization
- Clean separation into `img/`, `br/`, `marks/`, `shared/` subdirectories
- Each module has a single responsibility (SRP adherence)
- Barrel exports (`index.ts`) provide clean import paths

### Follows Established Patterns
- Plugin structure mirrors existing `wiki-link/` and `mermaid/` plugins
- Uses the same Milkdown utilities (`$remark`, `$nodeSchema`, `$markSchema`)
- Data flow pattern (remark plugin -> schema -> serialization) is consistent with project conventions

### Excellent Documentation
- `src/plugins/html-elements/CLAUDE.md` is comprehensive
- Documents the critical plugin ordering requirement clearly
- Includes data flow diagrams and troubleshooting guides

### Security-Conscious Design
- Explicit allowlist approach: only implemented elements are parsed
- No raw HTML passthrough to DOM
- Regex-based attribute extraction in `htmlParseUtils.ts` only extracts known attributes

### Good Test Coverage
- Unit tests for each module (collocated with source)
- Integration tests for DOM rendering verification
- BDD-style test naming (GIVEN/WHEN/THEN)

### VSCode-Agnostic
- The plugin remains purely UI-focused
- No Node.js or VSCode-specific dependencies
- Integration point (`ThorgMarkdownEditor.tsx`) remains clean

---

## Concerns

### IMPORTANT: Plugin Ordering is Fragile

**Issue**: The plugin must be split into two parts (`htmlElementsRemarkPlugins` before commonmark, `htmlElementsSchemaPlugins` after) due to commonmark's `remarkPreserveEmptyLinePlugin` removing `<br>` nodes.

**Impact**: This creates a **hidden coupling** that can easily be broken:
1. Future maintainers may not understand why the split is necessary
2. If someone copies the pattern without reading documentation, they'll get subtle bugs
3. The deprecated `htmlElementsPlugin` export could mislead developers

**Current Mitigation**: Documentation explains this, but runtime enforcement is missing.

**Recommendation**: Consider adding a runtime assertion or dev-mode warning if the plugins are detected in wrong order, similar to React's development mode warnings.

```typescript
// In htmlElementsSchemaPlugins, during editor initialization:
if (import.meta.env.DEV) {
  // Verify remark plugins were loaded by checking ctx state
}
```

**Severity**: IMPORTANT (not blocking, but increases maintenance risk)

---

### MINOR: Type Assertions in Mark Processing

**Location**: `/src/plugins/html-elements/marks/remarkHtmlMarks.ts`

```typescript
// Line 164
pendingContent.push(markNode as unknown as PhrasingContent);
// Line 166
result.push(markNode as unknown as PhrasingContent);
```

**Issue**: Double cast through `unknown` to `PhrasingContent` indicates a type mismatch between the custom `MarkMdastNode` interface and MDAST's `PhrasingContent`.

**Impact**: Low - this is internal to the remark plugin and doesn't leak to consumers.

**Recommendation**: Consider extending the MDAST types properly or documenting why the cast is necessary.

**Severity**: MINOR (no runtime impact, but code clarity could improve)

---

### MINOR: CSS Specificity

**Location**: `/src/plugins/html-elements/htmlElements.css`

```css
.ProseMirror mark { ... }
.ProseMirror kbd { ... }
```

**Issue**: Styles are scoped to `.ProseMirror` but could still conflict with consumer CSS if they have similarly scoped rules.

**Impact**: Low - standard practice for editor plugins.

**Recommendation**: Consider using CSS custom properties for theming flexibility.

**Severity**: MINOR (acceptable for plugin CSS)

---

### MINOR: Deprecated Export

**Location**: `/src/plugins/html-elements/index.ts` (lines 104-111)

```typescript
/**
 * @deprecated Use `htmlElementsRemarkPlugins` and `htmlElementsSchemaPlugins` separately.
 */
export const htmlElementsPlugin: MilkdownPlugin[] = [
  ...htmlElementsRemarkPlugins,
  ...htmlElementsSchemaPlugins,
];
```

**Issue**: The deprecated export still exists and could be used incorrectly.

**Recommendation**: Either remove it entirely or add a runtime warning when used.

**Severity**: MINOR (documentation warns against use)

---

## Simplification Opportunities

### None Identified

The implementation follows PARETO principles well:
- Surgical approach handles common HTML elements (80% use case) without complex generic HTML parsing
- Stack-based mark parsing handles nesting without over-engineering
- Reuses existing Milkdown patterns rather than inventing new abstractions

---

## Decision Points for Human Review

### Decision 1: Runtime Plugin Order Validation

**Question**: Should we add runtime validation for plugin ordering?

**Option A**: Keep documentation-only approach
- Pros: Simpler, no runtime overhead
- Cons: Easy to break silently

**Option B**: Add dev-mode assertion
- Pros: Fail-fast development experience
- Cons: Additional complexity, need to access Milkdown's internal state

**Recommendation**: Option B if Milkdown provides a clean way to check plugin state; otherwise Option A is acceptable.

---

## Approval Status

### APPROVED

The HTML elements plugin adheres to the established architecture patterns:

1. **UI Layer Boundary**: Maintained - no VSCode or server dependencies
2. **Dependency Direction**: Correct - plugins depend on Milkdown utilities, not vice versa
3. **Component Interface**: Unchanged - `ThorgEditorProps` contract not modified
4. **Plugin Structure**: Follows existing patterns (wiki-link, mermaid)
5. **Separation of Concerns**: Clean - remark transformation, schema definition, and CSS styling are separate
6. **Core Principles**: Adheres to DRY, SRP, KISS

The IMPORTANT concern about plugin ordering fragility is a known trade-off well-documented in the codebase. The minor concerns do not impact architectural integrity.

---

## Files Reviewed

| File | Assessment |
|------|------------|
| `src/plugins/html-elements/index.ts` | Clean plugin export structure |
| `src/plugins/html-elements/CLAUDE.md` | Excellent documentation |
| `src/plugins/html-elements/br/remarkHtmlBr.ts` | Follows remark plugin pattern |
| `src/plugins/html-elements/br/extendedHardbreakSchema.ts` | Clean schema extension |
| `src/plugins/html-elements/img/remarkHtmlImg.ts` | Follows remark plugin pattern |
| `src/plugins/html-elements/img/extendedImageSchema.ts` | Clean schema extension |
| `src/plugins/html-elements/marks/remarkHtmlMarks.ts` | Stack-based parsing, minor type concerns |
| `src/plugins/html-elements/marks/*.ts` | Consistent mark schema implementations |
| `src/plugins/html-elements/shared/htmlParseUtils.ts` | Focused utility functions |
| `src/components/ThorgMarkdownEditor.tsx` | Clean integration with correct plugin ordering |
| `src/dev/HtmlTestPage.tsx` | Appropriate dev-only test page |
| `src/App.tsx` | Navigation addition is dev-only concern |

---

*Review generated by Architecture Adherence Reviewer*
