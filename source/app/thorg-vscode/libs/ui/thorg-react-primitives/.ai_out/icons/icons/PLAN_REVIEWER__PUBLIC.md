# Plan Review

## Executive Summary

The plan is well-structured and demonstrates good understanding of the two-layer icon architecture. The phased approach is sensible and MVP-scoped appropriately. However, there are a few inconsistencies with existing code structure and some minor technical refinements needed.

**Recommendation**: APPROVED WITH MINOR REVISIONS

---

## Critical Issues (BLOCKERS)

None identified.

---

## Major Concerns

### 1. Directory Structure Inconsistency

**Concern**: The plan proposes `src/internal/icon/StackedPapersWithBadge/` but the existing codebase already has `src/internal/icon/PapersOverlaidOnEachOtherHasNumber/` (empty folder). Additionally, the plan shows `src/components/Button/` as the pattern but then proposes a different structure with `src/internal/` and `src/external/`.

**Why**: This creates confusion about naming. The existing folder name `PapersOverlaidOnEachOtherHasNumber` is more aligned with the plan's internal naming philosophy (visual description) but uses a different name than proposed.

**Suggestion**:
- Clarify whether `PapersOverlaidOnEachOtherHasNumber` should be used or `StackedPapersWithBadge`
- I recommend keeping `StackedPapersWithBadge` as it's more concise while still being visually descriptive
- Delete the existing empty folder or rename as part of Phase 2

### 2. BaseIcon Component May Be Over-Engineering

**Concern**: The plan introduces a `BaseIcon` component in Phase 1 before implementing any concrete icons. For a single icon implementation (MVP), this adds complexity before proving the abstraction is needed.

**Why**: YAGNI (You Aren't Gonna Need It) / KISS principles. The existing Button pattern does not have a `BaseButton` - each variant is handled via props and CSS classes.

**Suggestion**: Consider two approaches:
- **Option A (Recommended for MVP)**: Skip `BaseIcon` initially. Implement `StackedPapersWithBadge` directly with its own props. Extract common patterns to `BaseIcon` only when a second icon is added and patterns emerge.
- **Option B**: Keep `BaseIcon` but make it minimal - just a type definition for shared props, not a component.

---

## Simplification Opportunities (PARETO)

### 1. BaseIcon as Type Only, Not Component

**Current approach**: Create `BaseIcon.tsx` component + `BaseIcon.css`

**Simpler alternative**: Define `BaseIconProps` interface in a shared types file. Each icon component implements its own rendering. Extract to a component later if warranted.

**Value**: Avoids premature abstraction. Follows existing Button pattern which has no BaseButton.

### 2. External Icon CSS

**Current approach**: Plan implies external icons might have their own CSS

**Simpler alternative**: External icons should be pure wrappers - no CSS file needed. They only translate semantic props to internal icon props.

**Value**: Clearer separation - styling lives only in internal icons.

### 3. Count Validation in External vs Internal

**Current approach**: External icon validates `targetCount >= 2`, internal just displays count

**Simpler alternative**: This is correct and good. Just noting that runtime validation is appropriate here since it's a business rule.

---

## Minor Suggestions

### 1. Rename Phase 1

Change "Base Infrastructure" to "Shared Types" or combine with Phase 2 since it's minimal setup.

### 2. Testing Strategy Clarification

The plan mentions testing "Size prop changes SVG dimensions" but the proposed `BaseIconProps` shows `size` as optional with a default. Ensure tests cover both default and custom sizes.

### 3. aria-label Handling

The external icon `Omit<BaseIconProps, 'aria-label'>` is correct, but document clearly that external icons generate their own aria-label (e.g., `"2 target notes"`) based on `targetCount`.

### 4. Count Edge Cases

Plan mentions `count > 9` becomes "9+" but doesn't address:
- `count <= 0`: Should this throw? Display "0"?
- `count = 1` for internal icon: Valid visually even if external requires >= 2

**Suggestion**: Internal icon should accept any positive integer. External icon validates >= 2.

---

## Strengths

1. **Clear two-layer separation**: Internal (visual) vs External (semantic) naming is well-articulated and documented via CLAUDE.md files already in place.

2. **REQUIRED props for dynamic data**: Good explicit design - avoids magic defaults.

3. **Phased approach**: Sensible MVP scope with future icons clearly marked as out of scope.

4. **CSS Strategy**: Using `currentColor` and `prefers-color-scheme` aligns with Button pattern.

5. **Export Strategy**: Only exposing external icons from public API keeps the interface clean.

6. **Alignment with CLAUDE.md**: The plan acknowledges the existing CLAUDE.md files in `src/internal/icon/` and `src/external/icon/` that establish naming conventions.

7. **Testing approach**: BDD GIVEN/WHEN/THEN pattern matches existing Button tests.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions Before Implementation

1. **Clarify folder naming**: Reconcile `StackedPapersWithBadge` vs existing `PapersOverlaidOnEachOtherHasNumber` folder.

2. **Simplify BaseIcon**: Either:
   - Remove `BaseIcon` component and use shared types only (recommended), OR
   - Explicitly justify why a base component is needed for MVP with one icon

3. **Document count edge cases**: What happens with count <= 0 in internal icon?

### Suggestions to Consider (Not Required)

- Consider merging Phase 1 and Phase 2 since infrastructure is minimal
- External icons should not have `.css` files - pure wrappers only
