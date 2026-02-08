# Completed: Remove Unused Debug Screenshots from E2E Tests

## What was done

Removed intermediate debugging screenshots from E2E tests following Option A from the Pareto analysis. Playwright's built-in `screenshot: 'only-on-failure'` configuration provides sufficient debugging capability, making manual checkpoint screenshots redundant.

## Files modified

| File | Changes |
|------|---------|
| `e2e/mermaid-paste.spec.ts` | Removed all 9 `takeDebugScreenshot()` calls and the import |
| `e2e/table-styling.spec.ts` | Removed 1 redundant screenshot (line 32, `01-table-rendered.png`) |
| `e2e/helpers/editor-helpers.ts` | Removed the `takeDebugScreenshot` helper function (no longer used) |
| `ai_input/memory/auto_load/3_testing_strategy.md` | Updated documentation to reflect Playwright auto-capture |
| `CLAUDE.md` | Updated generated documentation |

## Screenshots removed vs kept

### Removed (10 total)
| File | Screenshots | Rationale |
|------|-------------|-----------|
| `mermaid-paste.spec.ts` | paste-01 through paste-09 (9 screenshots) | Intermediate debugging checkpoints - Playwright captures on failure |
| `table-styling.spec.ts` | `01-table-rendered.png` | Test verifies border programmatically; screenshot was not for explicit visual verification |

### Kept (5 total)
| File | Screenshots | Rationale |
|------|-------------|-----------|
| `table-styling.spec.ts` | `02-table-hover-rule-verified.png` | Comment explicitly states "visual verification" |
| `table-styling.spec.ts` | `03-table-full.png`, `04-full-page-with-table.png` | Final test explicitly for "visual verification should be done manually" |
| `transclusion-table-cell.spec.ts` | `01-cell-with-transclusion.png`, `02-full-table.png` | Final test explicitly for visual verification |

**Decision principle**: Screenshots were kept only when the test comments explicitly indicated they serve as "visual verification" artifacts for manual review.

## Test results

All 46 E2E tests pass:

```
46 passed (6.2s)
```

## Issues encountered

None. The regenerate_claude.sh script uses custom bash functions not available in this environment, so CLAUDE.md was updated manually with the same change made to the auto_load source file.

## Summary

- Removed 10 debug screenshots (9 from mermaid-paste + 1 from table-styling)
- Kept 5 visual verification screenshots (3 in table-styling + 2 in transclusion-table-cell)
- Removed unused `takeDebugScreenshot` helper function
- Updated documentation to clarify that Playwright auto-captures screenshots on failure
- Estimated test runtime improvement: ~500ms-2s per run (based on analysis estimates)
