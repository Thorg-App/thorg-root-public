# PLANNER Private Context - Phase 6: TypeScript SSE Client

## Analysis Summary

### Codebase Exploration Performed

1. **TypeScript Project Locations Verified**:
   - `thorg-core-shared-ts`: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/thorg-core-shared-ts/`
   - `thorg-core-ts`: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/thorg-core-ts/`
   - `thorg-presentation`: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/thorg-presentation/`
   - `webview/thorg`: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/webview/thorg/`

2. **Existing Patterns Analyzed**:
   - `ThorgServerClient.ts` - Interface pattern with `readonly baseUrl: ServerBaseUrl` and `readonly port: number`
   - `ThorgServerClientImpl.ts` - L0/L1 implementation pattern with axios
   - `ThorgServerClientContext.tsx` - React Context pattern with `useInitData()` hook
   - `webview/thorg/index.tsx` - Provider nesting structure
   - `ThorgViewVSC.tsx` - Component with props interface, useState for local state

3. **Kotlin SSE Types (Phase 5 Complete)**:
   - `SseEvent` - sealed interface with `eventId`, `timestampMillis`, `eventType`
   - `SseEventTypes` - object with `NOTE_IN_FOCUS = "noteInFocus"`, `ERROR = "error"`
   - `NoteInFocusSseEvent` - data class with `noteId`, `previousNoteId`
   - `SseErrorEvent` - data class for error events
   - All marked with `@OmniExport` (maps to `@JsExport` on JS target)

4. **SSE Endpoint Path**:
   - Path: `/sse/per-view/thorg-main-webview`
   - From: `ThorgServerConstants.Sse.PerView.THORG_MAIN_WEBVIEW`

5. **Kotlin/JS Import Pattern**:
   - Use `ThorgKotlinMP-thorgCoreShared` for Kotlin/JS type imports
   - Re-export through `thorg-core-shared-ts` for consumer code

6. **Integration Test Pattern**:
   - Uses `IntegFactory.integServerProvider.getServerClient()`
   - Vitest with `describe.sequential` for ordered tests
   - GIVEN/WHEN/THEN pattern
   - `awaitSettled()` for server synchronization

### Key Design Decisions

1. **SSE Types NOW Confirmed in d.ts** (B-1 RESOLVED):
   - Built d.ts at: `build/js/packages/ThorgKotlinMP-thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.d.ts`
   - Contains `com.thorg.core.shared.sse` namespace with:
     - `NoteInFocusSseEvent` (class)
     - `SseEvent` (interface)
     - `SseEventId` (class)
     - `SseEventTypes` (object with `NOTE_IN_FOCUS: string`)
     - `SseStreamId` (enum)
   - Issue was just that `kotlin-libs/` folder wasn't updated
   - Solution: Run `./gradlew copyKotlinJsLibsToVsc`

2. **Type-Safe Event Dispatch** (MC-1 RESOLVED):
   - `SseEventTypes.NOTE_IN_FOCUS` exports as `string`, not literal type
   - Define TypeScript-side `SseEventTypeValues` object with `as const`
   - This provides compile-time type safety for handler keys
   - Runtime values match Kotlin values (`'noteInFocus'`)

3. **No Zustand**:
   - Task doc specifies React `useState` for MVP
   - Keep it simple, Zustand can be added later if needed

4. **No outFactory for SSE Provider** (MC-3 RESOLVED):
   - SSE client runs in browser context
   - EventSource logs to console inherently
   - Adding outFactory would require threading for minimal benefit
   - YAGNI - can add later if needed

5. **Node.js Integration Test Challenge**:
   - Browser `EventSource` not available in Node.js
   - Use Node.js `http` module with manual SSE parsing
   - No blind delays - use polling with `waitForCondition()`

6. **ThorgViewVSC "Panel 1" Location**:
   - Lines 196-202 in `ThorgViewVSC.tsx`
   - Replace placeholder with SSE focus event display

### Files to Create/Modify

| File | Action | Location |
|------|--------|----------|
| `ThorgSSEClient.ts` | CREATE | `thorg-core-shared-ts/src/core/thorgClient/` |
| `sseEventWiring.ts` | CREATE | `thorg-core-shared-ts/src/core/thorgClient/sse/` |
| `index.ts` (sse) | CREATE | `thorg-core-shared-ts/src/core/thorgClient/sse/` |
| `ThorgSSEClientImpl.ts` | CREATE | `thorg-core-shared-ts/src/core/thorgClient/impl/` |
| `index.ts` (impl) | MODIFY | `thorg-core-shared-ts/src/core/thorgClient/impl/` |
| `index.ts` (thorgClient) | MODIFY | `thorg-core-shared-ts/src/core/thorgClient/` |
| `ThorgSSEClientContext.tsx` | CREATE | `webview/thorg/context/` |
| `index.tsx` | MODIFY | `webview/thorg/` |
| `ThorgViewVSC.types.ts` | MODIFY | `thorg-presentation/.../ThorgViewVSC/` |
| `ThorgViewVSC.tsx` | MODIFY | `thorg-presentation/.../ThorgViewVSC/` |
| `ThorgSSEClient.eventDelivery.integtest.ts` | CREATE | `thorg-core-ts/src/core/thorgClient/` |

### Verification Commands

```bash
# Copy Kotlin/JS artifacts to vscode project (Phase 6.0)
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew copyKotlinJsLibsToVsc

# Verify SSE types are in kotlin-libs
grep -q "com.thorg.core.shared.sse" \
  ${THORG_ROOT}/source/app/thorg-vscode/kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.d.ts

# Build TypeScript
cd ${THORG_ROOT}/source/app/thorg-vscode
npm run build

# Run unit tests
npm run test:unit

# Run integration tests
npm run test:integ
```

### Gap Analysis (Updated)

| Gap | Priority | Resolution |
|-----|----------|------------|
| G1: SSE types not in kotlin-libs | HIGH | RESOLVED - run `copyKotlinJsLibsToVsc` |
| G2: EventSource not in Node | MEDIUM | Use http module with manual parsing |
| G3: Stale stream detection | LOW | Deferred - EventSource auto-reconnects |
| G4: TS literal types for handlers | MEDIUM | RESOLVED - Define `SseEventTypeValues` with `as const` |

---

## Revision History

### v2 (2026-01-20) - Addressed Review Feedback

**Changes based on PLAN_REVIEWER feedback:**

1. **B-1 (BLOCKING) RESOLVED**:
   - Investigation showed SSE types ARE in the built d.ts
   - Issue was `kotlin-libs/` not updated
   - Phase 6.0 simplified to just run `copyKotlinJsLibsToVsc`

2. **MC-1 ADDRESSED**:
   - Added `SseEventTypeValues` TypeScript-side literals with `as const`
   - This provides compile-time type safety since Kotlin exports `string`, not literal

3. **MC-3 ADDRESSED**:
   - Decided NOT to include `outFactory` prop
   - SSE client uses console directly (browser context)
   - YAGNI - can add later if needed

4. **MN-1**: Renamed test file to `ThorgSSEClient.eventDelivery.integtest.ts`

5. **MN-3**: Using standard `describe()` instead of `describe.sequential`

**Plan Status**: READY FOR APPROVAL

### v1 (2026-01-20) - Initial Version for Phase 6

Created Phase 6 implementation plan based on:
- Task document `06-typescript-client.md` specifications
- Existing ThorgServerClient pattern analysis
- Phase 5 SSE Kotlin types

**Plan Status**: NEEDS REVISION (per review)
