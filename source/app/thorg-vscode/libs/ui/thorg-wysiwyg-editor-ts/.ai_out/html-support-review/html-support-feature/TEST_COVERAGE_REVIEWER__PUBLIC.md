# Test Coverage Review: HTML Elements Support Feature

## Summary

This feature adds support for inline HTML elements in the WYSIWYG editor across three phases:
- **Phase 1**: `<img>` with dimensions, `<br>` line breaks
- **Phase 2**: Text formatting marks (`<ins>`, `<u>`, `<mark>`, `<kbd>`)
- **Phase 3**: Subscript/superscript (`<sub>`, `<sup>`)

**Overall Assessment: PASS**

The test coverage is comprehensive and follows the project's testing standards (BDD GIVEN/WHEN/THEN pattern). Each module has collocated tests, and there is good integration testing at the component level.

---

## Test Coverage Analysis

### Unit Tests (Well Covered)

| Module | Test File | Coverage Quality |
|--------|-----------|------------------|
| `htmlParseUtils.ts` | `htmlParseUtils.test.ts` | Excellent - 186 lines, covers valid/invalid patterns, edge cases, quote styles |
| `remarkHtmlImg.ts` | `remarkHtmlImg.test.ts` | Excellent - 179 lines, tests MDAST transformation |
| `remarkHtmlBr.ts` | `remarkHtmlBr.test.ts` | Excellent - 186 lines, tests br detection and transformation |
| `extendedImageSchema.ts` | `extendedImageSchema.test.ts` | Excellent - 278 lines, tests parse/serialize logic in isolation |
| `extendedHardbreakSchema.ts` | `extendedHardbreakSchema.test.ts` | Excellent - 167 lines, tests origin tracking |
| `remarkHtmlMarks.ts` | `remarkHtmlMarks.test.ts` | Excellent - 355 lines, comprehensive mark parsing tests |
| `insertMark.ts` | `insertMark.test.ts` | Good - 231 lines, tests mark schema logic |
| `highlightMark.ts` | `highlightMark.test.ts` | Good - 192 lines |
| `kbdMark.ts` | `kbdMark.test.ts` | Good - 192 lines |
| `subMark.ts` | `subMark.test.ts` | Good - 192 lines |
| `supMark.ts` | `supMark.test.ts` | Good - 192 lines |

### Integration Tests (Good)

**File**: `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/htmlElements.integration.test.tsx` (364 lines)

Covers:
- Inline `<br>` tags rendering in DOM
- `<img>` with dimensions rendering
- Mixed HTML elements
- Standard markdown image rendering
- All mark elements (`<mark>`, `<ins>`, `<u>`, `<kbd>`)
- Nested marks
- Markdown formatting preserved
- Subscript and superscript
- Combined marks

### Test Structure Quality

**Strengths:**
1. Tests follow BDD GIVEN/WHEN/THEN pattern consistently
2. Tests are collocated with source files per CLAUDE.md guidelines
3. Unit tests isolate logic using mock state objects
4. Integration tests use React Testing Library appropriately
5. Data-driven tests using `it.each` for similar cases (e.g., `remarkHtmlMarks.test.ts` lines 3420-3433)
6. Each mark schema has its own test file (good SRP)

---

## Issues

### No CRITICAL Issues

No missing critical tests or broken test patterns found.

---

### IMPORTANT Issues

#### 1. Missing Round-Trip Serialization Tests

**Location**: `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/htmlElements.integration.test.tsx`

**Issue**: The integration tests only verify DOM rendering, not round-trip serialization (parse -> edit -> serialize). The comment in the test file (lines 1213-1220) acknowledges this:

```typescript
/**
 * Note: Testing serialization with fireEvent is unreliable for ProseMirror editors.
 * Playwright tests in the browser provide more reliable round-trip verification.
 */
```

**Impact**: Without round-trip tests, there's no automated verification that:
- `<img>` with dimensions serializes back to HTML (not markdown)
- `<br>` serializes back to `<br>` (not markdown hard break)
- Marks serialize back to their respective HTML tags

**Recommendation**: Add Playwright tests for round-trip verification as mentioned in CLAUDE.md testing strategy ("Use Playwright with Screenshots").

---

### OPTIONAL Suggestions

#### 1. Consider Adding Error Scenario Tests for Malformed HTML

**Location**: `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/shared/htmlParseUtils.test.ts`

The tests cover many edge cases but could benefit from explicit tests for malformed HTML that might appear in real documents:
- `<img src="x" width=100% >` (percentage dimensions)
- `<img src="x" width="100px">` (dimension with unit)
- Deeply nested marks beyond 3 levels

This is low priority since the current behavior is to gracefully ignore unsupported patterns.

#### 2. Consider Testing Plugin Load Order

**Location**: Plugin ordering is critical per CLAUDE.md documentation in `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/CLAUDE.md`

The documentation emphasizes that `htmlElementsRemarkPlugins` MUST load BEFORE commonmark and `htmlElementsSchemaPlugins` MUST load AFTER. There's no test verifying this ordering produces correct behavior vs incorrect ordering.

**Recommendation**: Consider adding a test that verifies the plugin order warning scenario (though this may be difficult to test in isolation).

---

## Test Execution Verification

To verify tests pass:
```bash
npx vitest run src/plugins/html-elements/
```

---

## Conclusion

The test coverage for this feature is **comprehensive and well-structured**. The tests follow project conventions (BDD pattern, collocated tests, React Testing Library). The only significant gap is round-trip serialization testing, which is acknowledged in the code and deferred to Playwright tests.

**Final Assessment: PASS**

The testing is adequate for the feature. The integration tests verify rendering, and unit tests verify parsing/serialization logic in isolation. Round-trip tests should be added via Playwright as a follow-up.
