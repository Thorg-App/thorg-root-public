# Plan Review: Split MarkdownEditorChangeApiRequest (Final Review)

## Executive Summary

The updated plan successfully addresses all critical technical concerns from the previous review while maintaining alignment with the human's explicit architectural requirement for two model methods. The plan is now technically sound and ready for implementation.

## Critical Issues (BLOCKERS)

**None remaining.**

All previously identified blockers have been resolved:
1. Status enum naming mismatch - Fixed (keeps existing names, adds MALFORMED)
2. `trySplit` returning null loses content - Fixed (uses sealed class)
3. Message field redundancy - Fixed (uses existing `message` field)

## Major Concerns

**None remaining.**

The concern about two model methods was based on my assessment of complexity. However, the human explicitly required this design:
> "Also note we will need to have 2 methods in ThorgMarkdownEditorModel one for native one for our editor as we know the shapes of requests differ (and as we can just pass these API requests straight through since they will be OMNI exported)."

Given this explicit requirement, two model methods that directly accept OmniExported types IS the intended design, not unnecessary complexity.

## Simplification Opportunities (PARETO)

The plan already represents the human's desired simplification:
- OmniExported types pass straight through (no intermediate `MarkdownEditorChangeRequest`)
- This is DRY - no duplication between API and internal types
- Two methods for two distinct formats is clearer than one method with mode switching

## Minor Suggestions

1. **Phase 2b could be Phase 2a**: The `trySplit` helper is a low-dependency change that could be done in parallel with Phase 1 for faster implementation.

2. **Consider adding KDoc**: Document why `ParsedNativeDocument` exists (future developers may wonder why we dont just use the existing `split()`).

3. **Test case suggestion**: Add test for edge case of empty document (`""`) - does it return `MarkdownOnly("")` or error?

## Strengths

1. **Clear sealed class for parsing**: `ParsedNativeDocument` with `WithFrontmatter` and `MarkdownOnly` variants properly handles all cases without losing content.

2. **Maintains wire format compatibility**: Adding `MALFORMED` status with `@SerialName("malformed")` is additive and backwards compatible.

3. **Uses existing API structure**: Leveraging the existing `message` field instead of adding a new field is cleaner.

4. **Well-structured reviewer feedback section**: Section 8 clearly documents what was accepted vs rejected with rationale.

5. **Comprehensive testing strategy**: Covers native, WYSIWYG, and cross-editor sync scenarios.

6. **Clear phase dependencies**: Each phase has explicit dependencies and verification steps.

## Verdict

- [x] APPROVED
- [ ] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Rationale

The plan now:
- Aligns with the human's explicit architectural requirements
- Resolves all critical technical issues from previous review
- Uses proper sealed class for parsing results
- Maintains backwards compatibility for wire format
- Has clear implementation phases with dependencies

---

## REVIEW_SUMMARY

**APPROVED**: All critical issues from the previous review have been addressed. The plan follows the human's explicit requirement for two model methods and properly handles edge cases.

## REMAINING_ISSUES

None blocking. Minor suggestions above are nice-to-haves.

## CONVERGENCE_STATUS

**converged**
