# Implementation Plan: Move Logging Infrastructure to Asgard & Wire OutFactory into Editor

**Plan Status**: CONVERGED (Iteration 1)

## 1. Problem Understanding

### Goal
Move the logging **implementation infrastructure** (not just interfaces) from `thorg-core-shared-ts` down to `asgard-core-shared-ts`, so that `thorg-wysiwyg-editor-ts` -- which depends on `@asgard/core-shared` but NOT on `thorg-core-shared-ts` -- can use proper structured logging via `OutFactory`. Then wire `OutFactory` into `ThorgMarkdownEditor` as an optional prop and replace `console.*` calls with structured `Out` logging.

### Key Constraints
1. **`thorg-wysiwyg-editor-ts`** depends ONLY on `@asgard/core-shared` (not `thorg-core-shared-ts`).
2. **`ClientLogOrigin`** is a thorg-specific enum. It must NOT move to asgard. The asgard layer generalizes this to `string`.
3. **Backward compatibility**: All existing imports from `@thorg/core-shared` must continue to work via re-exports.
4. **No breaking intermediate states**: Each phase must compile independently.
5. **No singletons**: `OutFactory` passed as prop / constructor parameter, not global.
6. **No thorg references in asgard**: No `[THORG]` prefixes, no `thorg://notes` links, no `ClientLogOrigin` in asgard code.

### Assumptions
- The editor's `ThorgEditorProps.outFactory` is **optional** -- when absent, `console.*` calls remain as fallback (for backward compatibility of consumers not yet providing it).
- `ConsoleOutFactory` in asgard will use `string` for origin (not the `ClientLogOrigin` enum).
- Thorg-core-shared-ts will re-export everything from asgard and adapt `ClientLogOrigin` to `string` for its existing callers.

---

## 2. High-Level Architecture

### What Moves to `asgard-core-shared-ts`

| Component | Current Location | Rationale for Moving |
|---|---|---|
| `LogLevel` enum | thorg-core-shared-ts | Needed by all Out implementations |
| `LogEntry` interface | thorg-core-shared-ts | Needed by LogSink |
| `LogEntryFactory` class | thorg-core-shared-ts | Needed by OutGeneral; `origin` generalized to `string` |
| `LogLevelUtil` functions | thorg-core-shared-ts | Needed by LogLevelProvider impls |
| `LogSink` interface | thorg-core-shared-ts | Needed by OutGeneral and ConsoleLogSink |
| `LogLevelProvider` interface | thorg-core-shared-ts | Needed by OutGeneral |
| `OutGeneral` class | thorg-core-shared-ts | Core Out implementation |
| `AllowAllLogLevelProvider` | thorg-core-shared-ts | Simplest provider, needed for ConsoleOutFactory |
| `ConfigBasedLogLevelProvider` | thorg-core-shared-ts | Common provider |
| `ConsoleLogSink` class | thorg-core-shared-ts | Needed for ConsoleOutFactory |
| `ConsoleOutFactory` class | thorg-core-shared-ts | Needed by editor dev bootstrap |
| `NoOpOut` class | thorg-core-shared-ts | Basic test utility |
| `NoOpOutFactory` class | thorg-core-shared-ts | Basic test utility |
| `AggregateSink` class | thorg-core-shared-ts | Multi-sink routing |
| `NoThrowLogSinkDecorator` | thorg-core-shared-ts | Safety wrapper |

### What Stays in `thorg-core-shared-ts`

| Component | Rationale |
|---|---|
| `ClientLogOrigin` enum | Thorg/VSCode-specific values (`vsc_main`, `vsc_webview_main`, `vsc_tests`) |
| `SpecialValType` | Thorg-specific special types |
| `ValError` class | Thorg-specific error wrapping |
| `LogEntryUtil` class | Can stay with `ClientLogOrigin` or move (see note below) |
| `Heartbeat` class | Imports from thorg-specific data types |
| Re-exports | All existing barrel exports stay for backward compat |

### Key Generalization: `ClientLogOrigin` -> `string`

In `asgard-core-shared-ts`, `LogEntry.origin` becomes `string` instead of `ClientLogOrigin` enum. `LogEntryFactory` constructor takes `string` instead of `ClientLogOrigin`. Thorg-core-shared-ts callers continue passing `ClientLogOrigin.MAIN_VSC` etc., which are string-valued enums -- they pass through naturally.

**Deliberate type widening note**: The thorg re-export of `LogEntry` will expose `origin: string` rather than `origin: ClientLogOrigin`. This is a deliberate widening that is safe because: (a) TypeScript string enums are assignable to `string` (writes work), and (b) any code doing `if (entry.origin === ClientLogOrigin.MAIN_VSC)` still works at runtime (string comparison). No adapter code is needed.

### `[THORG]` Prefix Handling

When `ConsoleLogSink` and `NoThrowLogSinkDecorator` move to asgard, the hardcoded `[THORG]` prefix must be replaced:
- **`ConsoleLogSink`**: Use the `logEntry.origin` field as prefix instead of hardcoded `[THORG]`. This makes the prefix reflect the actual origin (e.g., `[vsc_main]`, `[dev_bootstrap]`), which is more informative and asgard-neutral.
- **`NoThrowLogSinkDecorator`**: Use a generic prefix like `[LOG_SINK_ERROR]` instead of `[THORG][ERROR][LogSinkThrew]`.

### Data Flow After Change

```
ThorgMarkdownEditor (props.outFactory?)
  -> Out.warnNoWaiting(...)
    -> OutGeneral.warn(...)
      -> LogEntryFactory.createLogEntry(...)
        -> LogSink.logImpl(LogEntry)

DevBootstrapApp
  -> ConsoleOutFactory (from @asgard/core-shared)
    -> provides OutFactory to ThorgMarkdownEditor
```

---

## 3. Implementation Phases

### Phase 1: Move Logging Infrastructure to `asgard-core-shared-ts`

**Goal**: Move all logging implementation types to asgard, generalize `ClientLogOrigin` to `string`.

**Components Affected**:
- `libs/core-shared/asgard-core-shared-ts/src/logging/` -- new files added
- `libs/core-shared/thorg-core-shared-ts/src/core/logging/` -- files become re-exports

**Dependencies**: None (first phase).

#### Key Steps

1. **Create `LogLevel` enum in asgard**
   - File: `libs/core-shared/asgard-core-shared-ts/src/logging/data/LogLevel.ts`
   - Content: Identical logic to current `thorg-core-shared-ts` version.
   - **Anchor point**: Preserve `@AnchorPoint("anchor_point.W16frotggpJbPmYoDmNrmDVG.E")`.
   - **JSDoc**: Strip `thorg://notes/1yuohuz4yw0oqie12y23tkx` link. Keep functional docs.

2. **Create `LogLevelUtil` in asgard**
   - File: `libs/core-shared/asgard-core-shared-ts/src/logging/data/LogLevelUtil.ts`
   - Content: `getLogLevelSeverity()` and `shouldLogAtLevel()` -- identical logic.

3. **Create `LogEntry` interface in asgard** (generalized)
   - File: `libs/core-shared/asgard-core-shared-ts/src/logging/data/LogEntry.ts`
   - **Critical change**: `origin` field type is `string` (NOT `ClientLogOrigin` enum).
   - Include `LogEntryUtil` static class (it only does JSON.stringify -- no thorg-specific deps).
   - Include `CreateLogEntryParams` interface.
   - **Anchor points**: Preserve `@AnchorPoint("anchor_point.GuYod4n59FkOmqXxxEB6oalr.E")` and `@AnchorPoint("anchor_point.0X0tfqnwMTygiSQdmFhEAiQu.E")`.
   - **JSDoc**: Strip all `thorg://notes/...` links. Keep functional docs.

4. **Create `LogEntryFactory` in asgard** (generalized)
   - File: `libs/core-shared/asgard-core-shared-ts/src/logging/data/LogEntryFactory.ts`
   - Constructor takes `origin: string` instead of `ClientLogOrigin`.
   - Otherwise identical logic.
   - **JSDoc**: Strip `thorg://notes/sy5628o01z3whbj2fwgj7li` link.

5. **Create `LogSink` interface in asgard**
   - File: `libs/core-shared/asgard-core-shared-ts/src/logging/LogSink.ts`
   - Import `LogEntry` from local data barrel.

6. **Create `LogLevelProvider` interface in asgard**
   - File: `libs/core-shared/asgard-core-shared-ts/src/logging/LogLevelProvider.ts`
   - Import `LogLevel` from local data barrel.

7. **Create implementation files in asgard**
   - `libs/core-shared/asgard-core-shared-ts/src/logging/impl/OutGeneral.ts`
   - `libs/core-shared/asgard-core-shared-ts/src/logging/impl/AllowAllLogLevelProvider.ts`
   - `libs/core-shared/asgard-core-shared-ts/src/logging/impl/ConfigBasedLogLevelProvider.ts`
   - All import from asgard-local paths.

8. **Create sink/utility files in asgard**
   - `libs/core-shared/asgard-core-shared-ts/src/logging/ConsoleOut.ts` -- `ConsoleLogSink` + `ConsoleOutFactory`
     - **Important**: Replace `console.log('[THORG]: ' + ...)` with `console.log('[' + logEntry.origin + ']: ' + ...)` (use origin field instead of hardcoded `[THORG]`).
   - `libs/core-shared/asgard-core-shared-ts/src/logging/NoOpOut.ts`
   - `libs/core-shared/asgard-core-shared-ts/src/logging/NoOpOutFactory.ts`
     - **Note**: `NoOpOutFactory` has `static readonly INSTANCE`. This is a pre-existing pattern (stateless test utility). Preserve as-is; not introducing a new singleton.
   - `libs/core-shared/asgard-core-shared-ts/src/logging/AggregateSink.ts`
   - `libs/core-shared/asgard-core-shared-ts/src/logging/sink/decorator/NoThrowLogSinkDecorator.ts`
     - **Important**: Replace `[THORG][ERROR][LogSinkThrew]` with `[LOG_SINK_ERROR]: wanted_to_log=[...]`.
   - Create necessary barrel files: `sink/decorator/index.ts`, `sink/index.ts`

9. **Update asgard barrel** (`libs/core-shared/asgard-core-shared-ts/src/logging/index.ts`)
   - Export all new types.
   - Export `LogLevel` explicitly (named export).
   - Update `data/index.ts` to export new data types.

10. **Update asgard `data/index.ts`**
    - Add exports for: `LogLevel`, `LogLevelUtil` (functions), `LogEntry`, `LogEntryUtil`, `CreateLogEntryParams`, `LogEntryFactory`.

#### Verification
- `asgard-core-shared-ts` compiles independently.
- All new types are exported from the top-level barrel.
- No reference to `ClientLogOrigin`, `thorg-core-shared-ts`, `thorg://notes`, or any thorg package.
- No `[THORG]` string literals in asgard code.

---

### Phase 2: Convert `thorg-core-shared-ts` Logging Files to Re-exports

**Goal**: Replace thorg-core-shared-ts implementation files with re-exports from asgard, maintaining backward compatibility for all existing consumers.

**Components Affected**:
- `libs/core-shared/thorg-core-shared-ts/src/core/logging/` -- most files become re-exports

**Dependencies**: Phase 1 complete.

#### Key Steps

1. **Convert simple re-export files** (pattern: `export { X } from '@asgard/core-shared';`)
   - `LogLevel.ts` -> re-export from asgard
   - `LogLevelUtil.ts` -> re-export functions from asgard
   - `LogSink.ts` -> re-export from asgard
   - `LogLevelProvider.ts` -> re-export from asgard
   - `NoOpOut.ts` -> re-export from asgard
   - `NoOpOutFactory.ts` -> re-export from asgard
   - `AggregateSink.ts` -> re-export from asgard
   - `impl/OutGeneral.ts` -> re-export from asgard
   - `impl/AllowAllLogLevelProvider.ts` -> re-export from asgard
   - `impl/ConfigBasedLogLevelProvider.ts` -> re-export from asgard
   - `sink/decorator/NoThrowLogSinkDecorator.ts` -> re-export from asgard
   - `ConsoleOut.ts` -> re-export `ConsoleLogSink` and `ConsoleOutFactory` from asgard

2. **Handle `LogEntry.ts` carefully** -- this file has a DUAL role:
   - It defines `ClientLogOrigin` (stays in thorg).
   - It defines `LogEntry`, `LogEntryUtil`, `CreateLogEntryParams` (now in asgard).
   - **Approach**: Keep `ClientLogOrigin` definition in this file. Re-export `LogEntry`, `LogEntryUtil`, `CreateLogEntryParams` from asgard. Re-export `ValSerialized` from asgard (already done).
   - **Deliberate type widening**: The re-exported `LogEntry.origin` is now `string` instead of `ClientLogOrigin`. This is safe because TypeScript string enums are assignable to `string`. Consumers that write `origin: ClientLogOrigin.MAIN_VSC` continue to compile. Consumers that read `entry.origin === ClientLogOrigin.MAIN_VSC` continue to work at runtime (string comparison). Document this decision with a comment in the re-export file.
   - **Anchor points**: Remove anchor points from the thorg re-export stub (they now live in asgard).
   - **JSDoc**: Retain `thorg://notes` links in the thorg file as comments above the re-exports (these are thorg-specific documentation references).

3. **Handle `LogEntryFactory.ts`** -- this imports `ClientLogOrigin`:
   - **Approach**: Re-export `LogEntryFactory` from asgard. The asgard version takes `string` in its constructor. Thorg callers already pass `ClientLogOrigin.MAIN_VSC` which is a string-valued enum, so it is compatible without changes.

4. **Update `data/index.ts`**:
   - Ensure all re-exports flow through correctly.
   - Keep `ValError` and `SpecialValType` exports (these stay in thorg).

5. **Update top-level `logging/index.ts`**:
   - Minimal changes -- existing re-export patterns should still work since underlying files now re-export from asgard.

#### Verification
- `thorg-core-shared-ts` compiles.
- All existing consumers (`IntegFactory.ts`, `ThorgSSEClientContext.tsx`, `PreInitOutFactory.integtest.ts`, `WinstonDailyRotatingFileSink.test.ts`, etc.) compile without changes.
- Run: `npm run compile` from project root.

---

### Phase 3: Wire `OutFactory` into `ThorgMarkdownEditor`

**Goal**: Add `OutFactory` as an optional prop to the editor and replace `console.*` calls with structured logging.

**Components Affected**:
- `libs/ui/thorg-wysiwyg-editor-ts/src/external/ThorgMarkdownEditor.tsx`
- `libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevBootstrapApp.tsx`
- `libs/ui/thorg-wysiwyg-editor-ts/src/external/ThorgMarkdownEditor.test.tsx`

**Dependencies**: Phase 1 complete (Phase 2 is NOT required for this, since the editor depends on `@asgard/core-shared` directly).

#### Key Steps

1. **Add `outFactory` to `ThorgEditorProps`**
   - File: `ThorgMarkdownEditor.tsx`
   - Add: `outFactory?: OutFactory` (import from `@asgard/core-shared`)
   - Optional because: existing consumers (tests, future production integrations) should not break.

2. **Create `Out` instance via `useMemo`**
   - In `ThorgMarkdownEditor`, derive an `Out` instance from the optional `outFactory` prop:
     ```typescript
     const out = useMemo(
       () => outFactory?.getOutForClass('ThorgMarkdownEditor'),
       [outFactory]
     );
     ```
   - `useMemo` is the correct React pattern since `outFactory` comes from props. Do NOT use module-level creation.

3. **Replace `console.warn` in `ThorgMarkdownEditor`**
   - Current code checks `import.meta.env.DEV` and logs warning about `wikiLinkResolver` without `currentNoteId`.
   - New code: If `out` is available, use `out.warnNoWaiting(...)`. If not, fall back to `console.warn` (keeps working without OutFactory).

4. **Leave `console.error` calls in `html-elements/index.ts` as-is**
   - These are module-level assertion functions (`assertHtmlElementsPluginOrder`) that fire during plugin setup (before any component renders).
   - They do NOT have access to the `OutFactory` prop.
   - **Rationale**: 80/20 -- dev-only ordering guardrails, not production logging.

5. **Wire `ConsoleOutFactory` in `DevBootstrapApp.tsx`**
   - Create a `ConsoleOutFactory` instance at the DevBootstrapApp level.
   - Pass it as `outFactory` prop to `ThorgMarkdownEditor` -- this demonstrates the wiring.
   - Import `ConsoleOutFactory`, `AllowAllLogLevelProvider`, `LogEntryFactory` from `@asgard/core-shared`.
   - Use `'dev_bootstrap'` as the `LogEntryFactory` origin string.
   - **Keep existing `console.log` calls in DevBootstrapApp** for its own navigation logging. DevBootstrapApp is a dev harness, not production code. The key value is demonstrating `outFactory` prop wiring to the editor, not replacing every `console.log` in dev tooling.

6. **Update `ThorgMarkdownEditor.test.tsx`**
   - Verify existing tests still pass (outFactory is optional, so no changes needed).
   - Add one test verifying the editor renders correctly when `outFactory` is provided (using `NoOpOutFactory` from `@asgard/core-shared`).

7. **Internal propagation is YAGNI**
   - The editor's internal plugins (wiki-link, transclusion, mermaid) currently do NOT use logging.
   - Future: They could receive `Out` via React context if needed.
   - For now: Only the top-level `ThorgMarkdownEditor` component uses `Out`.

#### Verification
- `libs/ui/thorg-wysiwyg-editor-ts` compiles: `npm run build` in the editor directory.
- All editor tests pass: `npm run test:run` in the editor directory.
- Full project compile: `npm run compile` (or `./compile.sh`).
- Dev bootstrap renders correctly: `npm run dev` in the editor directory and visually verify.

---

### Phase 4: Add Tests in Asgard (OPTIONAL -- can be deferred to follow-up PR)

**Goal**: Ensure asgard has its own unit tests for the moved code.

**Rationale for deferral**: The thorg tests already verify correctness through the re-export chain. Adding asgard-specific tests is valuable but not blocking. This keeps the main PR focused on the move + wiring.

**Components Affected**:
- `libs/core-shared/asgard-core-shared-ts/src/logging/` -- new test files

**Dependencies**: Phases 1 and 2 complete.

#### Key Steps (if included)

1. **Create tests for moved code in asgard**:
   - `ConfigBasedLogLevelProvider.test.ts` -> asgard (tests pure LogLevel behavior)
   - `LogLevelUtil.test.ts` -> asgard (tests shouldLogAtLevel, etc.)
   - `ConsoleOutFactory.test.ts` -> asgard (factory creates Out instances)
   - `OutGeneral.test.ts` -> asgard (log routing, level filtering, sink delegation)
   - `NoOpOutFactory.test.ts` -> asgard (returns NoOpOut)
   - `AggregateSink.test.ts` -> asgard (multi-sink routing)

2. **Keep thorg-specific tests in thorg**:
   - `ValError.test.ts`, `ValError.integtest.ts` -- ValError is thorg-specific
   - `Heartbeat.test.ts` -- Heartbeat stays in thorg
   - Any test that references `ClientLogOrigin`

3. **Verify**: Run `npm run test` for both libraries.

---

## 4. Technical Considerations

### Generalization of `ClientLogOrigin` to `string`

The `LogEntry` interface in asgard uses `origin: string`. The `LogEntryFactory` constructor takes `origin: string`. TypeScript string enums are assignable to `string`, so `ClientLogOrigin.MAIN_VSC` (which is `'vsc_main'`) passes through without explicit casting. This is a clean generalization.

### `[THORG]` Prefix Removal in Asgard

Two files have hardcoded `[THORG]` prefixes:
- **`ConsoleLogSink`** (line 15): `console.log('[THORG]: ' + JSON.stringify(logEntry))` -> Change to `console.log('[' + logEntry.origin + ']: ' + JSON.stringify(logEntry))`. Uses the origin from the log entry, which is more informative and asgard-neutral.
- **`NoThrowLogSinkDecorator`** (line 15): `` console.error(`[THORG][ERROR][LogSinkThrew]: wanted_to_log=[...]`) `` -> Change to `` console.error(`[LOG_SINK_ERROR]: wanted_to_log=[...]`) ``.

### Anchor Point Preservation

The following anchor points MUST be preserved in the **asgard** versions (the real code location):
- `LogLevel.ts`: `@AnchorPoint("anchor_point.W16frotggpJbPmYoDmNrmDVG.E")`
- `LogEntry.ts`: `@AnchorPoint("anchor_point.GuYod4n59FkOmqXxxEB6oalr.E")`
- `LogEntry.ts`: `@AnchorPoint("anchor_point.0X0tfqnwMTygiSQdmFhEAiQu.E")`

The thorg re-export stubs should NOT retain the anchor points (the code has moved).

### `thorg://notes` Links in JSDoc

Files being moved to asgard (`LogEntry.ts`, `LogEntryFactory.ts`, `LogLevel.ts`) contain `thorg://notes/...` links. These must be **stripped** in the asgard versions (asgard must not reference thorg-specific documentation). The thorg re-export files can retain these links as comments above the re-export statements, preserving documentation traceability.

### `NoOpOutFactory.INSTANCE` Singleton

`NoOpOutFactory` has `static readonly INSTANCE: NoOpOutFactory = new NoOpOutFactory()`. This is a pre-existing pattern in the thorg codebase. It is a stateless test utility where the singleton concern is minimal. **Preserve as-is** -- this is not a new singleton being introduced but a pre-existing pattern being moved. Noting for transparency.

### `OutGeneral` Fallback Console Logging

`OutGeneral` has `console.error` calls as last-resort fallback when the sink fails. These are intentional and correct -- they are the emergency escape hatch when the logging infrastructure itself is broken. They should NOT be replaced with `Out` (that would be circular).

### `AggregateSink` Console Error

Same reasoning -- `console.error` in `AggregateSink` and `NoThrowLogSinkDecorator` is the correct last-resort fallback. Keep as-is.

### Optional `outFactory` Prop Pattern

The `ThorgMarkdownEditor` receives `outFactory?: OutFactory`. When absent, dev-only logging falls back to `console.*`. This ensures:
- Existing consumers don't break.
- Tests don't need to provide OutFactory unless testing logging behavior.
- Production consumers wire in their preferred OutFactory.

### Performance

`Out` instances should be created once per component lifecycle (not per render). Use `useMemo` with `outFactory` as dependency in the React component.

---

## 5. Testing Strategy

### Unit Tests (Phase 4 -- deferred/optional)

| Test | Library | What It Tests |
|---|---|---|
| `LogLevelUtil.test.ts` | asgard | `shouldLogAtLevel`, `getLogLevelSeverity` |
| `ConfigBasedLogLevelProvider.test.ts` | asgard | Level filtering |
| `ConsoleOutFactory.test.ts` | asgard | Factory creates Out instances |
| `OutGeneral.test.ts` | asgard | Log routing, level filtering, sink delegation |
| `NoOpOutFactory.test.ts` | asgard | Returns NoOpOut |
| `AggregateSink.test.ts` | asgard | Multi-sink routing |

### Integration Tests (Phases 1-3)

| Test | What It Verifies |
|---|---|
| Full compile (`./compile.sh`) | No broken imports after re-exports |
| Editor tests (`npm run test:run` in editor) | Editor still works with/without OutFactory |
| thorg-core-shared-ts tests | Backward compat -- existing tests pass unchanged |
| thorg-core-ts tests | IntegFactory still works |

### Edge Cases

- `ThorgMarkdownEditor` rendered without `outFactory` -- should not throw.
- `ThorgMarkdownEditor` rendered with `NoOpOutFactory` -- should not throw.
- `DevBootstrapApp` passes `ConsoleOutFactory` as `outFactory` prop to editor.

---

## 6. File Inventory

### Phase 1: New Files in `asgard-core-shared-ts`

| File | Action |
|---|---|
| `src/logging/data/LogLevel.ts` | CREATE (with anchor point, without thorg://notes link) |
| `src/logging/data/LogLevelUtil.ts` | CREATE |
| `src/logging/data/LogEntry.ts` | CREATE (generalized: `origin: string`, with anchor points, without thorg://notes links) |
| `src/logging/data/LogEntryFactory.ts` | CREATE (generalized: `origin: string`, without thorg://notes link) |
| `src/logging/data/index.ts` | MODIFY (add exports) |
| `src/logging/LogSink.ts` | CREATE |
| `src/logging/LogLevelProvider.ts` | CREATE |
| `src/logging/impl/OutGeneral.ts` | CREATE |
| `src/logging/impl/AllowAllLogLevelProvider.ts` | CREATE |
| `src/logging/impl/ConfigBasedLogLevelProvider.ts` | CREATE |
| `src/logging/ConsoleOut.ts` | CREATE (with origin-based prefix instead of `[THORG]`) |
| `src/logging/NoOpOut.ts` | CREATE |
| `src/logging/NoOpOutFactory.ts` | CREATE (with static INSTANCE -- pre-existing pattern) |
| `src/logging/AggregateSink.ts` | CREATE |
| `src/logging/sink/decorator/NoThrowLogSinkDecorator.ts` | CREATE (with `[LOG_SINK_ERROR]` prefix instead of `[THORG]`) |
| `src/logging/sink/decorator/index.ts` | CREATE |
| `src/logging/sink/index.ts` | CREATE |
| `src/logging/index.ts` | MODIFY (add exports) |

### Phase 2: Modified Files in `thorg-core-shared-ts`

| File | Action |
|---|---|
| `src/core/logging/data/LogLevel.ts` | MODIFY -> re-export from asgard (remove anchor point, keep thorg://notes as comment) |
| `src/core/logging/data/LogLevelUtil.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/data/LogEntry.ts` | MODIFY -> keep `ClientLogOrigin`, re-export rest from asgard (remove anchor points, keep thorg://notes as comments, document type widening) |
| `src/core/logging/data/LogEntryFactory.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/data/index.ts` | MODIFY (minimal -- ensure re-exports work) |
| `src/core/logging/LogSink.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/LogLevelProvider.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/impl/OutGeneral.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/impl/AllowAllLogLevelProvider.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/impl/ConfigBasedLogLevelProvider.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/ConsoleOut.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/NoOpOut.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/NoOpOutFactory.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/AggregateSink.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/sink/decorator/NoThrowLogSinkDecorator.ts` | MODIFY -> re-export from asgard |
| `src/core/logging/index.ts` | MODIFY (minimal -- may need to adjust exports) |

### Phase 3: Modified Files in `thorg-wysiwyg-editor-ts`

| File | Action |
|---|---|
| `src/external/ThorgMarkdownEditor.tsx` | MODIFY (add outFactory prop, useMemo for Out, replace console.warn) |
| `src/internal/dev/DevBootstrapApp.tsx` | MODIFY (create ConsoleOutFactory, pass as outFactory prop to editor; keep own console.log) |
| `src/external/ThorgMarkdownEditor.test.tsx` | MODIFY (add test with outFactory) |

### Phase 3: Files NOT Modified (Intentional)

| File | Reason |
|---|---|
| `src/internal/plugins/html-elements/index.ts` | Dev-only module-level assertions -- 80/20 says leave as console.error |
| `src/external/index.ts` | No changes needed -- `ThorgEditorProps` already re-exported |

---

## 7. Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Circular dependency between asgard and thorg | Build failure | Verify: asgard NEVER imports from thorg. Enforce via lint rule or compile check. |
| Re-export breaks existing consumers | Runtime failures | Phase 2 verification: compile full project before proceeding. |
| `string` vs `ClientLogOrigin` type mismatch | Type errors | TS string enums are assignable to `string`. Verified by inspection. Document in code. |
| Editor tests break with new prop | Test failures | `outFactory` is optional, default `undefined`. Existing tests need no changes. |
| `NoOpOut` in asgard differs from thorg version | Behavioral regression | Copy exact same implementation. |
| `[THORG]` prefix still in asgard code | Asgard references thorg | Explicit step in Phase 1 to replace with origin-based or generic prefix. |
| Anchor points lost during move | Broken cross-references | Explicit steps in Phase 1 to preserve anchor points in asgard versions. |

---

## 8. Open Questions / Decisions Needed

### Decision 1: `html-elements/index.ts` Console Calls

**Recommendation**: Leave as `console.error`. These are dev-only plugin ordering assertions at module level, not component-level logging. Threading OutFactory through Milkdown plugin setup would be significant overengineering.

**If the human disagrees**: We would need to create a module-level `Out` instance in the html-elements plugin (using a passed-in or context-based OutFactory), which adds coupling complexity.

### Decision 2: `LogEntryUtil` Location

**Recommendation**: Move to asgard alongside `LogEntry`. It has no thorg-specific dependencies (just does `JSON.stringify`).

### Decision 3: Test Migration Scope (Phase 4)

**Recommendation**: Defer Phase 4 to a follow-up PR. The thorg tests already verify the re-export chain works. Keep the main PR focused on the move + wiring (Phases 1-3).

---

## 9. Execution Order Summary

```
Phase 1: Create logging infra in asgard     (no existing code breaks)
  |
  v
Phase 2: Convert thorg files to re-exports  (backward compat verified)
  |
  +---> Phase 3: Wire OutFactory into editor (depends on Phase 1 only)
  |
  v
[Phase 4: Add tests in asgard]              (DEFERRED to follow-up PR)
```

Phases 2 and 3 can be done in parallel after Phase 1 (they don't depend on each other). Phase 3 depends on Phase 1 (needs `ConsoleOutFactory` in asgard) but NOT on Phase 2.

**Recommended execution**: Phase 1 -> Phase 2 -> Phase 3 (serial for simplicity, with compile verification between each).

---

## 10. Review Feedback Resolution Log

| # | Feedback Point | Resolution | Rationale |
|---|---|---|---|
| M1 | `LogEntry` type widening (origin: string vs ClientLogOrigin) | INCORPORATED | Added explicit documentation of the deliberate widening in Section 2 and Phase 2 Step 2. No code change needed. |
| M2 | `NoOpOutFactory.INSTANCE` singleton pattern | INCORPORATED | Added note in Phase 1 Step 8 and Section 4 acknowledging pre-existing pattern. No code change. |
| S1 | Defer Phase 4 (test migration) | INCORPORATED | Phase 4 marked as OPTIONAL / deferred to follow-up PR. Keeps main PR focused. |
| S2 | Keep `console.log` in DevBootstrapApp | INCORPORATED | Phase 3 Step 5 updated: DevBootstrapApp creates ConsoleOutFactory and passes it as prop, but keeps own console.log calls. |
| m1 | `useMemo` for Out instance | INCORPORATED | Phase 3 Step 2 now explicitly specifies `useMemo` pattern. Removed "module-level helper" alternative. |
| m2 | Barrel export ordering | ACKNOWLEDGED | Implementation detail; no plan change needed. |
| m3 | `[THORG]` prefix in ConsoleLogSink | INCORPORATED | Added to Section 2 (architecture), Phase 1 Step 8, Section 4, and risk table. ConsoleLogSink uses origin field; NoThrowLogSinkDecorator uses generic prefix. |
| m4 | Anchor point preservation | INCORPORATED | Added explicit steps in Phase 1 Steps 1, 3 and Phase 2 Step 2. Added to Section 4 and risk table. |
| m5 | `thorg://notes` links in JSDoc | INCORPORATED | Added to Phase 1 Steps 1, 3, 4 and Phase 2 Step 2. Added to Section 4. Strip from asgard, retain in thorg re-export stubs. |
