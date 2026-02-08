# PLAN_REVIEWER Public Context: PreInitializerServerIndependentCommandFactory

## Review Summary

**Status**: APPROVED WITH MINOR REVISIONS

The plan is well-structured, follows existing patterns, and correctly solves the discoverability problem.

## Key Findings

### No Blockers
- Plan follows existing factory patterns exactly
- Minimal dependency surface (only `OutFactory`)
- Correctly preserves pre-gate-check registration requirement

### Minor Suggestions (Non-blocking)
1. Consider shorter factory name: `PreInitCommandFactory`
2. Method naming: Consider `getThorgPreInitCommands()` for consistency with "Thorg" prefix
3. Verify `CommandTitleGenerator` handles `thorg.workspace.initialize`

## Implementation Notes for EXECUTOR

### Files to Create/Modify
| File | Action |
|------|--------|
| `src/vscode/startup/commandFactory/PreInitializerServerIndependentCommandFactory.ts` | CREATE |
| `src/vscode/startup/commandFactory/index.ts` | UPDATE - add export |
| `src/extension.ts` | UPDATE - use factory, remove helper function |
| `src/vscode/commands/dev/sub/commands/packageJson/impl/updaters/PackageJsonCommandsUpdater.ts` | UPDATE - include new factory |

### Critical Requirements
1. Command MUST be registered before gate check (line ~79 in extension.ts)
2. Factory instantiation uses `preInitOutFactory` at runtime
3. Factory instantiation uses `mocks.outFactory` in `PackageJsonCommandsUpdater`

### Verification Commands
```bash
./compile.sh
npm run test
# Then run the package.json update dev command
```

## Risks Assessment

**Low Risk**: This is a pure refactoring. The command already exists and works. No behavioral changes expected.
