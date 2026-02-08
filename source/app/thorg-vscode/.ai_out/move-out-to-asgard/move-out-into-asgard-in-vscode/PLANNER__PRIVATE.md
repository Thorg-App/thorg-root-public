# PLANNER Private State: Move Logging to Asgard

## Session Context
- **Date**: 2026-01-26
- **Branch**: move-out-into-asgard-in-vscode
- **Task**: Move logging interfaces from thorg-core-shared-ts to asgard-core-shared-ts
- **Iteration**: 2 (addressed reviewer feedback)

## Research Summary

### Files Analyzed
1. **Source files to move** (all in `thorg-core-shared-ts/src/core/logging/`):
   - `Out.ts` - Out and OutFactory interfaces (15 lines)
   - `data/Val.ts` - Val class and value() function (58 lines)
   - `data/ValType.ts` - ValType class and SpecialValType (~230 lines with many static instances)
   - `data/UserSpecificity.ts` - enum (7 lines)
   - `data/LogEntry.ts` - contains ValSerialized interface to extract

2. **Files that stay** (thorg-specific):
   - `data/SpecialValType.ts` - NEW file to create (extracted from ValType.ts)
   - `data/ValError.ts` - extends Val, thorg-specific error wrapping
   - `data/LogEntry.ts` - LogEntry, ClientLogOrigin, etc.
   - `data/LogLevel.ts` - thorg-specific log levels
   - `data/LogEntryFactory.ts` - factory
   - `NoOpOut.ts`, `ConsoleOut.ts`, `NoOpOutFactory.ts` - implementations
   - `LogSink.ts`, `AggregateSink.ts`, `LogLevelProvider.ts` - infrastructure
   - `impl/*`, `sink/*` - all implementations

### Usage Analysis

**Heavy usage across codebase**:
- `Val` and `ValType` used in 50+ files across:
  - `src/` (thorg-vscode extension)
  - `thorg-core-shared-ts/`
  - `thorg-core-ts/`
  - `webview/`
  - `thorg-presentation/` (hooks/useHeartbeat.ts)

- `SpecialValType` used in 2 files:
  - `src/vscode/userIO/outputToUser/errors/ErrorReportFormatter.ts` (lines 230-231)
  - `thorg-core-ts/src/core/logging/combinedLogs/readin/data/ReadInLogLineUtil.ts` (lines 315-321)

**Critical insight**: All usage is via imports from `thorg-core-shared-ts` or `'@thorg/core-shared'`. The re-export strategy will maintain full backward compatibility.

### Dependency Structure Verified
```
asgard-core-shared-ts (no dependencies)
    ↑
thorg-core-shared-ts (depends on @asgard/core-shared)
    ↑
thorg-core-ts (depends on @thorg/core-shared)
    ↑
thorg-presentation (depends on @thorg/core-shared)
    ↑
thorg-vscode/src + thorg-vscode/webview
```

### Browser Safety Verification
All code to move is browser-safe:
- No Node.js imports (fs, path, etc.)
- Pure TypeScript types and classes
- Only uses JSON.stringify for serialization

### Current asgard-core-shared-ts State
- Nearly empty: just exports `ASGARD_CORE_SHARED_VERSION = '0.0.1'`
- Has `src/asgard/core/` folder pattern in thorg-core-shared-ts that could inform structure, but we're creating fresh `src/logging/` for simplicity

## Key Decisions Made (Iteration 2)

### ValType Strategy - CRITICAL DECISION

**Decision**: Move ALL ValType static instances to asgard (no split)

**Analysis performed**:
1. Counted ~60+ static instances in ValType
2. Identified thorg-named ones: NOTE, VAULT_NAME, THORG_SERVER_STDOUT, etc.
3. Analyzed what they actually are: string identifiers with UserSpecificity enum
4. Considered alternatives:
   - Split (class inheritance) - complex, TS doesn't support static member augmentation well
   - Keep all in thorg - doesn't accomplish user's goal
   - Move all - simple, works, slight semantic impurity

**Rationale for moving all**:
1. **80/20 Principle**: Simple solution that works vs complex solution for semantic purity
2. **User's explicit request**: User asked to move ValType to asgard
3. **No actual coupling**: String constants are just strings - no code dependency
4. **Avoid complexity**: TypeScript class inheritance for static members is messy
5. **Single source of truth**: One place for ValType is cleaner than two

**Trade-off acknowledged**: Asgard will have thorg-named string constants. This is acceptable.

### SpecialValType Strategy

**Decision**: Keep SpecialValType in thorg-core-shared-ts (as separate file)

**Rationale**:
- Contains `thorg://notes/*` documentation links
- Clearly thorg-specific (Client/Server doc note IDs)
- Small surface area (used in 2 files only)
- ValType.DOC_NOTE_ID_V2 and ValType.ERROR will inline the string values instead of referencing SpecialValType

### Phase 4 Removal

**Decision**: Removed Phase 4 (add asgard dependency to presentation)

**Rationale**:
- Unnecessary optimization
- Re-exports work fine
- Out of scope for this task

## Risks Identified

1. **Import path in ValError**: Must correctly import from asgard now
2. **Barrel exports**: Chain of re-exports may need careful verification
3. **Build order**: asgard must compile before thorg-core-shared-ts
4. **SpecialValType extraction**: Need to create new file and ensure exports work

## Plan Status
- [x] Research phase complete
- [x] PUBLIC plan written (v1)
- [x] PRIVATE state written (v1)
- [x] Reviewer feedback received
- [x] PUBLIC plan updated (v2) - addressed ValType/SpecialValType split
- [x] PRIVATE state updated (v2)
- [ ] Implementation pending (for IMPLEMENTOR agent)

## Notes for Next Session
- The `SpecialValType` constants have anchor points - keep those doc links intact when extracting to separate file
- ValType.DOC_NOTE_ID_V2 uses string "CLIENT_DOC_NOTE_ID" and ValType.ERROR uses "ERROR_TS" - inline these
- All tests stay in thorg-core-shared-ts - they test the re-export chain works

## Reviewer Feedback Addressed

| Reviewer Issue | Resolution |
|----------------|------------|
| ValType static instances contain thorg-specific types | Accepted trade-off: move all, semantic impurity is acceptable for simplicity |
| SpecialValType contains thorg-specific identifiers | Keep SpecialValType in thorg-core-shared-ts as separate file |
| Phase 4 should be removed | Removed from scope |
| Test file strategy underspecified | Clarified: all tests stay in thorg, verify re-export chain |
| Implementation files not listed | Added explicit list of files that stay in thorg |
