# PLANNER Private Notes: Auto-Save Configuration Defaults

## Analysis Summary

### Current State
- `package.json` has `contributes.configuration` (generated, for Thorg's own settings)
- `package.json` has `contributes.commands` (generated)
- NO `configurationDefaults` section exists

### Key Decision: Direct Edit vs Code Generation

Considered whether to follow the pattern of `PackageJsonConfigurationUpdater` but concluded:

1. `configurationDefaults` is fundamentally different from `configuration`:
   - `configuration` = Thorg's custom settings (complex, many, need TypeScript integration)
   - `configurationDefaults` = defaults for VSCode's built-in settings (simple, static)

2. Adding code generation for a 6-line static declaration violates KISS and 80/20:
   - Would need new TypeScript types
   - Would need new updater class
   - Would need to integrate with the dev command system
   - All for something that will rarely/never change

3. The existing generators (`PackageJsonConfigurationUpdater`, command updaters) solve the problem of keeping TypeScript and JSON in sync. We don't have that problem here.

### Package.json Location
The `configurationDefaults` should be added at line ~386, after the `configuration` array closes and before `menus`.

### Deep Memory Location Choice
Chose to put in `thorg-vscode/ai_input/memory/deep/` rather than root `ai_input/memory/deep/` because:
- This is VSCode extension specific
- Not relevant to Kotlin/server code
- Follows the pattern of the existing local deep memory

### Deep Memory Filename Convention
**Reviewer Feedback**: Use kebab-case, not snake_case.
**Resolution**: ACCEPTED. The local thorg-vscode deep memory uses kebab-case (`in-test-code-be-liberal-with-library-usage.md`). While root-level deep memories use snake_case, we should follow the LOCAL convention.
- Original: `vscode_configuration_defaults_vs_configuration.md`
- Corrected: `vscode-configuration-defaults-vs-configuration.md`

### No Tests Needed
This is purely declarative. VSCode's extension host handles the contribution. We cannot meaningfully unit test "does VSCode read our package.json correctly" - that's VSCode's responsibility.

Manual verification during development is sufficient.

## Review Feedback Incorporated
- Filename convention corrected to kebab-case
- Plan updated at both locations in PLANNER__PUBLIC.md

## Implementation Ready
Plan is complete and actionable. No blockers identified.

## Convergence Status
Plan approved by reviewer with minor correction applied. Ready for implementation.
