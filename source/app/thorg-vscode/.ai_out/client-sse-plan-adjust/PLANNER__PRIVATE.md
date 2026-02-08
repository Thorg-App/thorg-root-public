# PLANNER Private Notes - client-sse-plan-adjust

## Task Summary

Adjust Phase 6 (TypeScript Client) SSE plan to:
1. Remove Zustand dependency (doesn't exist yet)
2. Wire SSE directly in ThorgViewVSC.tsx with React state
3. Create ThorgSSEClient interface in thorg-core-shared-ts
4. Add specific integration test with polling

## Iteration 2: Plan Review Response

### Reviewer Feedback Received

1. **Wiring Gap (MUST ADDRESS)**: Plan didn't specify where `ThorgSSEClientImpl` is instantiated or how `serverBaseUrl` is obtained in webview context.

2. **Non-Blocking Suggestions**:
   - Mark stale detection as Phase 2
   - Add explicit exports
   - Add `readonly baseUrl` to interface
   - Add unknown event type handling

### Actions Taken

1. **Wiring Gap Resolution**:
   - Examined existing `ThorgServerClientContext.tsx` and `webview/thorg/index.tsx`
   - Found existing pattern: `InitDataProvider` -> `ThorgServerClientProvider` -> `App` -> `ThorgViewVSC`
   - Added new section documenting parallel pattern for SSE client
   - Specified new `ThorgSSEClientContext.tsx` file with full implementation
   - Showed exact changes to `index.tsx` for provider wiring

2. **All non-blocking suggestions incorporated**:
   - All were low-cost, aligned with KISS/Pareto/consistency
   - No suggestions rejected

### Key Discovery

The `serverBaseUrl` is already available via `useInitData()` hook from `InitDataContext`. The SSE client can reuse this exact mechanism - no new messaging from extension host required. This simplifies implementation significantly.

## Key Analysis

### Current State
- Original plan references Zustand store that doesn't exist
- ThorgViewVSC.tsx already has:
  - `thorgServerClient` prop of type `ThorgServerClient | null`
  - React state management with `useState`
  - Effect hooks for fetching data
  - Placeholder "Panel 1" content (lines 197-201)

### Architecture Constraints
- `thorg-core-shared-ts`: Browser-compatible, NO NodeJS deps. SSE interface goes here.
- `thorg-core-ts`: NodeJS-dependent. Integration tests go here.
- `thorg-presentation`: React components, VSCode-agnostic. ThorgViewVSC lives here.
- `webview`: Webview-specific wiring. Context providers live here.

### Key Design Decisions

1. **ThorgSSEClient Interface Location**: `thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts`
   - Parallel to ThorgServerClient (request/response vs server-push)
   - Browser-compatible (uses EventSource API)

2. **State Management**: Simple React useState in ThorgViewVSC
   - No Zustand dependency needed for MVP
   - Focus note info can be managed locally

3. **SSE Connection Wiring**:
   - New `ThorgSSEClientContext.tsx` in webview layer
   - Uses existing `initializationData.serverBaseUrl` from `InitDataProvider`
   - ThorgViewVSC receives SSE client as prop, uses useEffect to establish connection

4. **Integration Test Strategy**:
   - Location: `thorg-core-ts/src/core/thorgClient/ThorgSSEClient.integtest.ts`
   - Uses polling (50ms interval, 5s timeout) NOT blind delays
   - Changes focus via existing `enqueueVisitEventByNotePath` API
   - Verifies SSE events received for both note changes

### Reviewed Files
- `/source/libraries/kotlin-mp/doc/plan/sse/phases/todo-2nd-batch/06-typescript-client.md` - Original plan
- `/source/app/thorg-vscode/thorg-presentation/src/components/vsc/view/ThorgViewVSC/ThorgViewVSC.tsx` - Target component
- `/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts` - Interface pattern
- `/source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/ThorgServerClientRecordVisit.integtest.ts` - Test pattern
- `/source/libraries/kotlin-mp/doc/plan/sse/phases/todo/02-event-type-design.md` - SSE event types
- `/source/app/thorg-vscode/webview/thorg/context/ThorgServerClientContext.tsx` - Wiring pattern (NEW in iteration 2)
- `/source/app/thorg-vscode/webview/thorg/index.tsx` - Provider tree (NEW in iteration 2)

### Questions Resolved
- Q: Where does SSE client interface go?
  A: `thorg-core-shared-ts` (browser compatible)

- Q: Where do integ tests go?
  A: `thorg-core-ts/src/core/thorgClient/` per existing CLAUDE.md

- Q: How to avoid blind delays in test?
  A: Use polling with `await` and timeout pattern

- Q: Where is `ThorgSSEClientImpl` instantiated?
  A: In new `ThorgSSEClientContext.tsx`, parallel to `ThorgServerClientContext.tsx`

- Q: How does webview get `serverBaseUrl`?
  A: From existing `InitDataProvider` via `useInitData()` hook - no new messages needed
