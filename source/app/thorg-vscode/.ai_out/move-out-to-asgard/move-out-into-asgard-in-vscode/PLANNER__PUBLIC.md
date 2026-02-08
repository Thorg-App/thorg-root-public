# Implementation Plan: Move Logging Interfaces to asgard-core-shared-ts

## Revision History
- **v2 (2026-01-26)**: Addressed reviewer feedback on ValType/SpecialValType split strategy

---

## 1. Problem Understanding

### Goal
Move foundational logging interfaces/classes from `thorg-core-shared-ts` to `asgard-core-shared-ts` to establish proper dependency hierarchy where:
- `asgard-core-shared-ts` is the foundational browser-safe library (lowest level)
- `thorg-core-shared-ts` depends on `asgard-core-shared-ts`

### Items to Move
1. **`UserSpecificity`** enum - Classification for value sensitivity
2. **`ValSerialized`** interface - Serialized representation of Val (extract from LogEntry.ts)
3. **`ValType`** class + ALL static instances - Type classification for logged values
4. **`Val`** class + **`value()`** function - Core value wrapper for structured logging
5. **`Out`** interface + **`OutFactory`** interface - Logging output abstraction

### Items That Stay in thorg-core-shared-ts
1. **`SpecialValType`** constants - Contains thorg-specific doc note references (`thorg://notes/*`)
2. **`ValError`** class - Extends Val, thorg-specific error handling
3. **`LogEntry`**, **`LogLevel`**, **`LogEntryFactory`** - thorg-specific logging infrastructure
4. **All implementations**: `NoOpOut`, `NoOpOutFactory`, `ConsoleOut`, `OutGeneral`, sinks, etc.

### Key Constraints
- `asgard-core-shared-ts` must remain browser-safe (no Node.js dependencies)
- All existing imports in consumers must continue to work
- No breaking changes to existing API consumers
- Follow DRY, SRP, KISS principles

### Assumptions
1. ValType static instances are string identifiers with no code dependency - moving them doesn't create logical coupling
2. Re-exports from thorg-core-shared-ts will maintain backward compatibility
3. The move does not affect the Kotlin/JVM side (they have their own Val implementations)

---

## 2. Design Decision: ValType Strategy

### Decision: Move ALL ValType Static Instances to Asgard

**Rationale (applying 80/20 principle):**

| Factor | Analysis |
|--------|----------|
| **What ValType instances are** | String identifiers + UserSpecificity enum. No code logic, no thorg imports. |
| **Splitting complexity** | Would require class inheritance or module augmentation. TS doesn't support static member augmentation well. Consumers would need to import from two places. |
| **Semantic concern** | Yes, `NOTE`, `VAULT_NAME`, `THORG_SERVER_*` are thorg concepts by name. But names are documentation, not dependencies. |
| **User request** | The user explicitly asked to move ValType to asgard. |
| **KISS** | Simple solution (move all) vs complex solution (split) - simple wins. |

**Trade-off acknowledged**: Asgard will contain string constants with thorg-specific naming. This is acceptable because:
- No actual code coupling (just strings)
- Avoids inheritance/augmentation complexity
- Single source of truth for ValType
- Backward compatible with zero consumer changes

### SpecialValType Stays in thorg-core-shared-ts

**Rationale:**
- Contains `thorg://notes/*` documentation links (clearly thorg-specific)
- Has Client/Server doc note ID structure specific to thorg architecture
- Used in thorg-core-ts for error/doc note type detection
- Small surface area (used in 2 files for string comparisons)

**Handling the coupling:**
- `ValType.DOC_NOTE_ID_V2` and `ValType.ERROR` currently reference `SpecialValType.Client.*`
- **Solution**: Inline the string constants directly in ValType (they're just strings)
- `SpecialValType` continues to export the same string values for runtime comparison use

---

## 3. High-Level Architecture

### Dependency Flow After Migration

```
asgard-core-shared-ts
  └── src/logging/
        ├── data/
        │     ├── UserSpecificity.ts    (enum)
        │     ├── ValSerialized.ts      (interface)
        │     ├── ValType.ts            (class + ALL static instances)
        │     ├── Val.ts                (class + value function)
        │     └── index.ts              (barrel export)
        ├── Out.ts                      (Out + OutFactory interfaces)
        └── index.ts                    (barrel export)

thorg-core-shared-ts
  ├── depends on: @asgard/core-shared
  └── src/core/logging/
        ├── data/
        │     ├── SpecialValType.ts     (STAYS - thorg-specific constants)
        │     ├── ValError.ts           (extends Val from asgard)
        │     ├── LogEntry.ts           (uses Val, ValSerialized from asgard)
        │     ├── LogLevel.ts           (stays - thorg-specific)
        │     ├── UserSpecificity.ts    (re-export from asgard)
        │     ├── Val.ts                (re-export from asgard)
        │     ├── ValType.ts            (re-export from asgard)
        │     └── index.ts              (re-exports from asgard + local)
        ├── impl/                       (stays - implementations)
        ├── sink/                       (stays - implementations)
        ├── Out.ts                      (re-export from asgard)
        └── index.ts                    (re-exports from asgard + local)
```

### Interface Contracts

**No changes to public API**. All consumers continue importing from:
- `'thorg-core-shared-ts'` or
- `'@thorg/core-shared'`

The re-exports ensure backward compatibility.

---

## 4. Implementation Phases

### Phase 1: Create asgard-core-shared-ts Logging Structure

**Goal**: Set up folder structure and create core interfaces in asgard.

**Components Affected**: `asgard-core-shared-ts/src/`

**Key Steps**:

1. Create directory structure:
   - `asgard-core-shared-ts/src/logging/`
   - `asgard-core-shared-ts/src/logging/data/`

2. Create `UserSpecificity.ts` - copy enum as-is

3. Create `ValSerialized.ts` - extract interface from LogEntry.ts:
   ```typescript
   export interface ValSerialized {
     value: any;
     isUndefined?: boolean;
     type: string;
     user_specificity: string;
     description?: string;
     name?: string;
   }
   ```

4. Create `ValType.ts`:
   - Copy class and ALL static instances
   - **Important**: Inline the SpecialValType references:
     ```typescript
     // Instead of: static DOC_NOTE_ID_V2 = new ValType(SpecialValType.Client.DOC_NOTE_ID, ...)
     // Use:
     static DOC_NOTE_ID_V2 = new ValType('CLIENT_DOC_NOTE_ID', UserSpecificity.USER_AGNOSTIC);
     static ERROR = new ValType('ERROR_TS', UserSpecificity.USER_SPECIFIC);
     ```
   - Remove SpecialValType import (not needed in asgard)

5. Create `Val.ts` - copy class and value function:
   - Update imports to use local ValType and ValSerialized

6. Create `Out.ts` - copy interfaces:
   - Update import to use local Val

7. Create barrel exports:
   - `asgard-core-shared-ts/src/logging/data/index.ts`
   - `asgard-core-shared-ts/src/logging/index.ts`

8. Update `asgard-core-shared-ts/src/index.ts` to export logging module

**Dependencies**: None

**Verification**:
- `npm run compile:asgard-core-shared` passes
- All types are exported correctly from `@asgard/core-shared`

---

### Phase 2: Create SpecialValType as Separate File (if needed)

**Goal**: Ensure SpecialValType is properly separated from ValType.

**Note**: SpecialValType already exists in the same file as ValType. After moving ValType, we need to ensure SpecialValType continues to work.

**Components Affected**: `thorg-core-shared-ts/src/core/logging/data/`

**Key Steps**:

1. Create `SpecialValType.ts` as standalone file (extract from ValType.ts):
   ```typescript
   // thorg-core-shared-ts/src/core/logging/data/SpecialValType.ts
   export const SpecialValType = {
     Client: {
       DOC_NOTE_ID: "CLIENT_DOC_NOTE_ID",
       ERROR_TS: "ERROR_TS"
     },
     Server: {
       DOC_NOTE_ID: "SERVER_DOC_NOTE_ID",
       THROWABLE_KT: "THROWABLE_KT",
     }
   };
   ```
   (Keep existing documentation and anchor points)

2. Update barrel export in `data/index.ts` to export SpecialValType

**Dependencies**: None (can be done in parallel with Phase 1)

**Verification**:
- TypeScript compiles
- SpecialValType is exported from `@thorg/core-shared`

---

### Phase 3: Update thorg-core-shared-ts to Import from Asgard

**Goal**: Remove duplicated code and re-export from asgard.

**Components Affected**: `thorg-core-shared-ts/src/core/logging/`

**Key Steps**:

1. Update `UserSpecificity.ts` to re-export from asgard:
   ```typescript
   export { UserSpecificity } from '@asgard/core-shared';
   ```

2. Update `Val.ts` to re-export from asgard:
   ```typescript
   export { Val, value } from '@asgard/core-shared';
   ```

3. Update `ValType.ts` to re-export from asgard:
   ```typescript
   export { ValType } from '@asgard/core-shared';
   // Note: SpecialValType is now in its own file
   ```

4. Update `LogEntry.ts`:
   - Change `ValSerialized` to import from asgard:
   ```typescript
   import { ValSerialized } from '@asgard/core-shared';
   export type { ValSerialized };  // Re-export for backward compatibility
   ```
   - Keep `LogEntry`, `ClientLogOrigin`, `LogEntryUtil`, `CreateLogEntryParams` locally

5. Update `Out.ts` to re-export from asgard:
   ```typescript
   export { Out, OutFactory } from '@asgard/core-shared';
   ```

6. Update `ValError.ts`:
   - Update imports to use asgard:
   ```typescript
   import { Val, ValType, ValSerialized } from '@asgard/core-shared';
   ```

7. Update `data/index.ts` barrel to include SpecialValType export:
   ```typescript
   export * from './SpecialValType';
   // ... other re-exports
   ```

**Dependencies**: Phase 1 and Phase 2 complete

**Verification**:
- `npm run compile:core-shared` passes
- No TypeScript errors in thorg-core-shared-ts

---

### Phase 4: Verify Downstream Consumers

**Goal**: Ensure all consumers continue to work without changes.

**Components Affected**:
- `thorg-core-ts`
- `thorg-presentation`
- `thorg-vscode/src`
- `thorg-vscode/webview`

**Key Steps**:

1. Run full compile:
   ```bash
   ./compile.sh
   ```

2. Run all tests:
   ```bash
   npm run test
   ```

3. Verify no import changes needed in consumers (they import from `thorg-core-shared-ts` which re-exports)

4. Verify SpecialValType usage still works:
   - `ErrorReportFormatter.ts` uses `SpecialValType.Client.DOC_NOTE_ID`
   - `ReadInLogLineUtil.ts` uses `SpecialValType.Client.*` and `SpecialValType.Server.*`

**Dependencies**: Phase 3 complete

**Verification**:
- `./compile.sh` passes
- `npm run test` passes
- No runtime errors

---

## 5. Technical Considerations

### Browser Safety
All moved code is browser-safe:
- `UserSpecificity` - pure enum, no dependencies
- `ValSerialized` - pure interface
- `ValType` - pure class with string enum-like properties
- `Val` - pure class, uses only JSON.stringify
- `Out`/`OutFactory` - pure interfaces

### Implementation Files That Stay in thorg-core-shared-ts
- `NoOpOut.ts` - implements Out interface
- `NoOpOutFactory.ts` - implements OutFactory interface
- `ConsoleOut.ts` - implements Out interface
- `OutGeneral.ts` - implements Out interface
- All files in `impl/` directory
- All files in `sink/` directory
- `LogLevelProvider.ts`
- `AggregateSink.ts`

### Import Path Strategy
```typescript
// Consumer code - NO CHANGES needed
import { Val, ValType, Out, OutFactory, SpecialValType } from 'thorg-core-shared-ts';

// Internal thorg code that stays
import { Val, ValType } from '@asgard/core-shared';  // New pattern for internal

// Asgard-level code
import { Val, ValType, Out } from '@asgard/core-shared';  // Or relative imports
```

### Potential Circular Dependencies
None expected. The dependency flow is:
```
UserSpecificity <- ValType <- Val <- Out
                          <- ValSerialized
```
This is a clean DAG.

---

## 6. Testing Strategy

### Test Files
- **Keep all tests in thorg-core-shared-ts**: Tests verify the re-exported functionality works correctly
- `Val.test.ts` stays - tests Val behavior (works with re-exported Val)
- `ValError.test.ts`, `ValError.integtest.ts` stay - test thorg-specific ValError

### Integration Tests
- Run full test suite: `npm run test`
- Run VSCode tests: `npm run test:vscode`

### Key Scenarios to Verify
1. Creating Val with all ValType options
2. Val.toJson() serialization
3. ValError.toJson() serialization (uses Val from asgard)
4. LogEntry creation (uses Val.toJson())
5. Out implementations receive Val correctly
6. WebView logging (browser context) works
7. SpecialValType comparisons work (ErrorReportFormatter, ReadInLogLineUtil)

### Edge Cases
- `Val` with `undefined` value (isUndefined flag)
- `Val` with `null` value
- Circular object references in Val value

---

## 7. Open Questions / Decisions Resolved

| Question | Decision |
|----------|----------|
| Should all ValType static instances move? | YES - they are string identifiers, no code coupling |
| Should ValType be split? | NO - complexity doesn't justify semantic purity |
| Should SpecialValType move? | NO - stays in thorg (contains thorg:// doc links) |
| Should ValError move? | NO - thorg-specific error handling |
| Need to update package.json dependencies? | NO - thorg-core-shared-ts already depends on @asgard/core-shared |
| Should Val.test.ts move to asgard? | NO - keep tests in thorg, they verify re-export chain works |
| Should Phase 4 (direct asgard imports to presentation) be done? | REMOVED from scope - unnecessary optimization |

---

## 8. File Checklist

### Files to Create (in asgard-core-shared-ts)
- [ ] `src/logging/data/UserSpecificity.ts`
- [ ] `src/logging/data/ValSerialized.ts`
- [ ] `src/logging/data/ValType.ts` (with inlined string constants)
- [ ] `src/logging/data/Val.ts`
- [ ] `src/logging/data/index.ts`
- [ ] `src/logging/Out.ts`
- [ ] `src/logging/index.ts`

### Files to Update (in asgard-core-shared-ts)
- [ ] `src/index.ts` (add logging exports)

### Files to Create (in thorg-core-shared-ts)
- [ ] `src/core/logging/data/SpecialValType.ts` (extracted from ValType.ts)

### Files to Update (in thorg-core-shared-ts)
- [ ] `src/core/logging/data/UserSpecificity.ts` (re-export)
- [ ] `src/core/logging/data/Val.ts` (re-export)
- [ ] `src/core/logging/data/ValType.ts` (re-export, remove SpecialValType)
- [ ] `src/core/logging/data/LogEntry.ts` (import ValSerialized from asgard)
- [ ] `src/core/logging/Out.ts` (re-export)
- [ ] `src/core/logging/data/ValError.ts` (update imports)
- [ ] `src/core/logging/data/index.ts` (add SpecialValType export)

---

## 9. Success Criteria

1. **Compilation**: `./compile.sh` passes with no errors
2. **Tests**: `npm run test` passes with no failures
3. **No Consumer Changes**: All existing imports work without modification
4. **Type Safety**: Full TypeScript type checking preserved
5. **Runtime**: Extension runs correctly, logging works
6. **SpecialValType**: String comparisons work correctly in ErrorReportFormatter and ReadInLogLineUtil

---

## 10. Rollback Plan

If issues arise:
1. Revert files in thorg-core-shared-ts to original content
2. Remove created files in asgard-core-shared-ts
3. Update asgard-core-shared-ts/src/index.ts to remove logging export

The changes are isolated and easily reversible since we're using re-exports for backward compatibility.
