# Phase 4: Integration Verification & Cleanup

**Parent:** [react_flow_move-high-level.md](../../react_flow_move-high-level.md)

**Depends on:** Phase 3 (Component migration complete)

## Goal

Full system verification and cleanup of any migration artifacts.

## Context

With all code moved, this phase ensures the entire system works together correctly and cleans up any loose ends.

## Sub-tasks

### 4.1 Full Compile

```bash
./compile.sh
```

Fix any remaining import issues, type errors, or build failures.

### 4.2 Run Full Test Suite

```bash
# All library tests
npm run test

# Core tests
npm run test:core

# Presentation tests
npm run test:presentation

# React-flow tests
cd libs/ui/thorg-react-flow && npm run test
```

### 4.3 Run VSCode Extension Tests

```bash
npm run test:vscode
```

### 4.4 Clean Up Dead Code

- Remove any unused imports
- Delete any orphaned files
- Remove temporary compatibility shims (if any)
- Clean up any `// TODO: remove after migration` comments

### 4.5 Verify Storybook (if applicable)

```bash
npm run build-storybook
```

Ensure ReactFlow stories still work.

### 4.6 Update Documentation

- Update any README files that reference old file locations
- Update architecture diagrams if needed
- Ensure CLAUDE.md references are correct

### 4.7 Build and Test Extension

```bash
# Build extension
./build.sh

# Run extension (manual test)
./run.sh
```

Manual verification:
- Open a note with graph visualization
- Verify ReactFlow renders correctly
- Test edge styling
- Test layout controls

## Testing

- [ ] `./compile.sh` passes
- [ ] `npm run test` passes (all unit tests)
- [ ] `npm run test:vscode` passes (VSCode tests)
- [ ] `npm run build-storybook` passes (if applicable)
- [ ] `./build.sh` succeeds (extension builds)
- [ ] Manual E2E: ReactFlow works in running extension

## Exit Criteria

- [ ] All automated tests pass
- [ ] Extension builds successfully
- [ ] ReactFlow renders correctly in extension
- [ ] No dead code or orphaned files
- [ ] Documentation updated

## Cleanup Checklist

### Files to Check for Dead Imports

- [ ] `thorg-presentation/src/index.ts`
- [ ] `thorg-presentation/src/components/index.ts`
- [ ] Any files that previously imported ReactFlow components directly

### Potential Orphaned Files

- [ ] Old ReactFlow component files (should be deleted in Phase 3)
- [ ] Old edge styling files
- [ ] Temporary compatibility wrappers

### Documentation to Update

- [ ] `thorg-presentation/README.md` (if exists)
- [ ] Architecture diagrams showing component locations
- [ ] Any developer guides referencing file paths

## Final Verification Commands

```bash
# Full build pipeline
./compile.sh

# All tests
npm run test
npm run test:vscode

# Build extension
./build.sh

# Package extension (optional)
# Creates .vsix file
vsce package
```

## Success Criteria

The migration is complete when:

1. **Build**: `./compile.sh` passes with no errors
2. **Tests**: All test suites pass
3. **Function**: ReactFlow works correctly in the extension
4. **Clean**: No dead code, orphaned files, or migration TODOs remain
5. **Documented**: File locations in docs match actual locations

## Rollback Plan

If critical issues are found:
1. Git revert to pre-migration state
2. Document the issue encountered
3. Address the issue before re-attempting migration
