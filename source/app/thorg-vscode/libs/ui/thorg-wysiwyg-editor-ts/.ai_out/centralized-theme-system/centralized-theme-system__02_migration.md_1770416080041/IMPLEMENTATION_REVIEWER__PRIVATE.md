# Implementation Review: Private Notes (Phase C)

## Review Methodology

1. Read plan sections 10-16, implementor public notes, and prior review notes
2. Ran `npm run test` -- all vitest tests pass
3. Ran `npx playwright test` -- all 65 Playwright tests pass (18 new, 47 existing)
4. Reviewed full git diff (HEAD~1..HEAD) for Phase C commit
5. Read all 6 modified/new files in full
6. Verified screenshots visually (table: scholarly horizontal rules, transclusion: left-border + source pill)
7. Cross-referenced existing test patterns (beforeEach usage in 7 other spec files)
8. Verified no test was removed -- only 2 assertions relaxed (both justified)
9. Verified CSS specificity fix is targeted and correct

## Key Verification Points

### Fixture correctness:
- `craft-table` fixture: 3 cols x 4 data rows -- sufficient for verifying both row separators and absence of column separators
- `craft-transclusion` fixture: single `![[tips-and-tricks]]` transclusion -- clean isolation
- `craft-transclusion-nested` fixture: `![[features]]` -- contains nested transclusions for future nesting tests
- All 3 fixtures registered in TEST_FIXTURES map and FixtureId type union

### Existing test changes verified:
- `table-styling.spec.ts` line 48-49: Old assertion `not.toBe('rgba(0, 0, 0, 0)')` removed. New assertion `toBeDefined()`. Justified: Craft theme can have transparent header background.
- `table-styling.spec.ts` line 122: Hover variable regex expanded from `#hex` to `#hex|rgba()`. Justified: some themes express hover as rgba.
- `transclusion-table-cell.spec.ts` line 102-114: Old assertion checked "not transparent background". New assertion checks "has a resolved value". Justified: Craft uses transparent background intentionally.

### DRY violation identified:
- 7 other spec files use `test.beforeEach` for common setup
- New specs repeat setup in every test body (12x in transclusion, 6x in table)
- This is inconsistent with codebase conventions and creates unnecessary duplication

### Unused import caught:
- `waitForEditorReady` imported but never directly called in `craft-transclusion-design.spec.ts`
- `gotoWithFixture` calls `waitForEditorReady` internally, so the import is dead

### CSS specificity fix verified:
- Only the table container rule affected (`.milkdown-theme-nord table` -> `.milkdown .milkdown-theme-nord table`)
- Adds ONE class of specificity -- minimal escalation
- Well-commented with WHY explanation
- Fix is in scope because it was discovered during Phase C testing (Craft theme's `borderRadius: '0'` surfaced the Tailwind override)
