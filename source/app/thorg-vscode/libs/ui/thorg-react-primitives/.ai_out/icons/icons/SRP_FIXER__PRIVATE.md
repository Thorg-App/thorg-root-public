# SRP_FIXER Private State

## Task Completed

Analyzed the icon system implementation for SRP violations.

## Files Analyzed

1. `/src/internal/icon/PapersOverlaidOnEachOtherHasNumber/PapersOverlaidOnEachOtherHasNumber.tsx`
2. `/src/external/icon/WikiLinkHasMultipleTargetNotesIcon/WikiLinkHasMultipleTargetNotesIcon.tsx`
3. `/src/internal/icon/types.ts`
4. Related CSS and test files

## Key Decisions

### Decision: `formatBadgeCount` is NOT a violation

I initially considered whether `formatBadgeCount` should be extracted since it's a "helper function." However, applying the Change Together Test:

- Q: "When would formatBadgeCount change?"
- A: "When we want to display counts differently in the badge"
- Q: "Is that the same reason the icon would change?"
- A: "Yes - both are visual presentation concerns"

Therefore, keeping `formatBadgeCount` in the internal icon is CORRECT SRP - it's cohesive with the visual rendering responsibility.

### Decision: Validation in external icon is NOT a violation

The validation `targetCount < 2` could be seen as "business logic" that should be elsewhere. However:

- The validation enforces the semantic meaning of "multiple targets"
- It exists specifically because this is a "WikiLink Has MULTIPLE Targets" icon
- If domain rules change (e.g., "multiple" means >= 3), this is the correct place to change

Extracting validation would create scattered responsibility - the semantic meaning of "multiple targets" would be split across files.

## Alternative Considered and Rejected

**Alternative:** Extract `formatBadgeCount` into a shared utility

**Rejected because:**
1. No other consumers need this logic currently
2. The formatting rules (0 for negative, 9+ for >9) are visual decisions specific to this icon
3. Would create artificial coupling if another icon had different display rules

Following PARETO principle - only refactor when there's a real problem.

## Test Results

- 41 tests pass
- No lint errors
- No changes needed
