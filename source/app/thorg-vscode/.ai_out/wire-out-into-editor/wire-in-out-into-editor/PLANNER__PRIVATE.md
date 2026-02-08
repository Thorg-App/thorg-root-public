# PLANNER Private Context

## Key Codebase Facts Discovered

### Asgard `Out` Interface (current)
- Location: `libs/core-shared/asgard-core-shared-ts/src/logging/Out.ts`
- Only has `*NoWaiting` methods (void return). No async methods.
- `OutFactory` interface also defined here.

### Thorg `Out` (re-export)
- `libs/core-shared/thorg-core-shared-ts/src/core/logging/Out.ts` -> simply re-exports from `@asgard/core-shared`

### OutGeneral in thorg-core-shared-ts
- Has BOTH async methods (error, warn, info, debug, etc.) AND NoWaiting methods.
- The NoWaiting methods simply call the async methods without awaiting.
- **NOTE**: The asgard `Out` interface only defines NoWaiting methods. OutGeneral implements more methods than the interface requires. When moving to asgard, the `Out` interface may need to be extended with the async methods, OR OutGeneral can implement the extra async methods without them being on the interface. Current approach: keep existing Out interface, OutGeneral just has extra methods.

### ConsoleOutFactory (current in thorg)
- Takes `LogLevelProvider` and `LogEntryFactory` in constructor.
- Creates a `ConsoleLogSink` internally.
- `getOutForClass` returns `OutGeneral`.

### Editor package.json
- Already has `"@asgard/core-shared": "file:../../core-shared/asgard-core-shared-ts"` dependency.
- Already has tsconfig reference to asgard.
- Does NOT depend on `thorg-core-shared-ts`.

### ConsoleOutFactory consumers (2 places)
1. `thorg-core-ts/src/testUtil/testSetup/IntegFactory.ts` - imports from `@thorg/core-shared`
2. `webview/thorg/context/ThorgSSEClientContext.tsx` - imports from `@thorg/core-shared`

### Console calls in editor
1. `ThorgMarkdownEditor.tsx` line 200: `console.warn(...)` - dev-only, checks wikiLinkResolver + currentNoteId
2. `html-elements/index.ts` line 100, 106: `console.error(...)` - dev-only plugin ordering assertions
3. `DevBootstrapApp.tsx` line 208, 213: `console.log(...)` - wiki link click navigation logging

### Data types already in asgard
- `Val`, `value()`, `ValType`, `ValSerialized`, `UserSpecificity`
- Several thorg files already re-export from asgard: `Val.ts`, `ValType.ts`, `UserSpecificity.ts`

### Files that are ALREADY re-exports in thorg
- `Out.ts` -> re-exports from `@asgard/core-shared`
- `data/Val.ts` -> re-exports from `@asgard/core-shared`
- `data/ValType.ts` -> re-exports from `@asgard/core-shared`
- `data/UserSpecificity.ts` -> re-exports from `@asgard/core-shared`

### `NoOpOut` has extra methods beyond `Out` interface
- Has `log(logLevel, message, ...values)` method -- not on the `Out` interface.
- Has `dataError`, `dataErrorNoWaiting` -- IS on the Out interface (checked: yes, `dataErrorNoWaiting` is on the asgard Out interface).
- Has async versions: `debug`, `error`, `info`, `warn`, `dataError` -- NOT on the asgard `Out` interface.
- **Implication**: When moving `NoOpOut` to asgard, need to either:
  - (a) Add async methods to `Out` interface in asgard, OR
  - (b) Only implement what's on the interface (the NoWaiting methods) in asgard's NoOpOut
  - **Decision**: Since `OutGeneral` also has async methods, it's cleaner to extend the `Out` interface. BUT the Out interface was intentionally kept to NoWaiting methods. Let me check the consumers.
  - The consumers in the editor only need `warnNoWaiting`, `errorNoWaiting`, etc. (NoWaiting methods).
  - **Safest approach**: Move NoOpOut as-is (with extra methods). The `Out` interface stays as-is. NoOpOut simply implements more than required. TypeScript structural typing handles this fine.

### Important: `infoHighlightNoWaiting` is on the `Out` interface
Confirmed from asgard Out.ts. This is already there.

### `[THORG]` prefix facts (verified in iteration 1)
- `ConsoleLogSink` line 15: `console.log('[THORG]: ' + JSON.stringify(logEntry))`
- `NoThrowLogSinkDecorator` line 15: `console.error('[THORG][ERROR][LogSinkThrew]: wanted_to_log=[...]')`
- Both must change when moved to asgard.

### Anchor points in logging files (verified in iteration 1)
- `LogLevel.ts`: `@AnchorPoint("anchor_point.W16frotggpJbPmYoDmNrmDVG.E")`
- `LogEntry.ts`: `@AnchorPoint("anchor_point.GuYod4n59FkOmqXxxEB6oalr.E")`, `@AnchorPoint("anchor_point.0X0tfqnwMTygiSQdmFhEAiQu.E")`
- `SpecialValType.ts`: 4 anchor points (this file stays in thorg, no concern)

### `thorg://notes` links in logging files (verified in iteration 1)
- `LogEntry.ts`: 4 links
- `LogEntryFactory.ts`: 1 link
- `LogLevel.ts`: 1 link
- `SpecialValType.ts`: 4 links (stays in thorg, no concern)

## Design Decisions Made
1. `ClientLogOrigin` stays in thorg -- asgard uses `string` for `origin`.
2. `html-elements/index.ts` console calls stay as-is (80/20).
3. `outFactory` is optional prop on `ThorgEditorProps`.
4. `DevBootstrapApp` creates `ConsoleOutFactory` and passes as prop, but keeps own `console.log` calls (dev harness, not production code).
5. Tests are deferred to follow-up PR (Phase 4 optional).
6. `ConsoleLogSink` uses `logEntry.origin` instead of `[THORG]` prefix in asgard version.
7. `NoThrowLogSinkDecorator` uses `[LOG_SINK_ERROR]` instead of `[THORG][ERROR][LogSinkThrew]`.
8. Anchor points preserved in asgard versions, removed from thorg re-export stubs.
9. `thorg://notes` links stripped from asgard versions, retained in thorg re-export stubs.
10. `NoOpOutFactory.INSTANCE` preserved as pre-existing pattern (stateless test utility).
11. `useMemo` is the correct React pattern for Out instance (not module-level).

## Review Iteration Status
- **Iteration 1**: All feedback incorporated or acknowledged. Plan CONVERGED.
