# Plan Summary: Create thorg-ui-test-tools Library

## What We Are Doing
Creating a new shared library `thorg-ui-test-tools` under `libs/ui/` to consolidate duplicate mock theme data used by tests and Storybook stories.

## Why
Two identical ~155-line files exist in:
- `libs/ui/thorg-react-flow/src/test/mockThemes.ts`
- `thorg-presentation/src/test-utils/storybook/mockThemes.ts`

This violates DRY. The original comment stating "one file is over-engineering" no longer applies since 24 files now consume these mocks.

## Implementation Phases

| Phase | Description | Effort |
|-------|-------------|--------|
| 1 | Create library scaffolding (package.json, tsconfig files) | Small |
| 2 | Migrate mock theme code to new library | Small |
| 3 | Update 22 consumer files to import from new library | Medium |
| 4 | Delete duplicate files | Small |
| 5 | Update documentation (CLAUDE.md, layering diagram) | Small |

## Key Decisions Made
- **Library location:** `libs/ui/thorg-ui-test-tools/` (Purple layer, allows future React deps)
- **Package name:** `thorg_thorg-ui-test-tools` (follows existing convention)
- **Consumption:** devDependency via file reference (no npm publish)
- **Build:** No build step needed; uses bundler mode with direct TS imports

## Verification Checklist
- [ ] `./compile.sh` passes
- [ ] `npm run test` passes
- [ ] `npm run build-storybook` passes

## Estimated Total Effort
~1-2 hours of focused work. Mechanical changes dominate (updating 22 import statements).
