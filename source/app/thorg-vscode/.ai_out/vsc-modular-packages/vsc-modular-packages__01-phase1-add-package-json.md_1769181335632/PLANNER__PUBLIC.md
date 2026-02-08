# Phase 1: Add package.json - PUBLIC Context

## Summary

This plan adds minimal `package.json` files to 4 TypeScript libraries, preparing them for npm workspaces in future phases.

## Actions Required

1. **CREATE** 3 new files:
   - `thorg-core-shared-ts/package.json`
   - `thorg-core-ts/package.json`
   - `thorg-presentation/package.json`

2. **UPDATE** 1 existing file:
   - `thorg-vscode-shared-ts/package.json` (rename package, add private and exports)

## Key Decisions

- Preserve existing scripts in `thorg-vscode-shared-ts/package.json` for backward compatibility
- Use `./` prefix for all path references (consistency with exports field)
- Keep description field in updated file (useful documentation)

## Documented Deviation

**thorg-vscode-shared-ts scripts preserved:** The task specification template shows a minimal package.json without scripts. This plan intentionally preserves the existing `clean`, `compile`, `watch`, and `test` scripts because they are functional and used by developers. Removing them would break existing workflows.

## Dependencies

- None for this phase (dependencies are Phase 4)

## Verification

After implementation, run:
1. `./compile.sh` - must succeed
2. `npm run test` - must pass

## Next Phase

Phase 2 (02-phase2-enable-workspaces) will add the `workspaces` field to root package.json.

---

## Review Iteration Log

### Iteration 1 (Initial Review)

**Reviewer Verdict:** APPROVED WITH MINOR REVISIONS

**Feedback Received:**
- Add explicit DEVIATION_EXPLANATION for preserving scripts in `thorg-vscode-shared-ts/package.json`

**Response:**
- INCORPORATED: Added DEVIATION_EXPLANATION block in Phase 1.4 of the plan

**Rationale:** The reviewer's suggestion is valid. Documenting intentional deviations from task templates improves clarity and prevents future confusion about the "correct" state.

---

## Convergence Status

READY_FOR_IMPLEMENTATION: YES
ITERATION_COMPLETE: YES
