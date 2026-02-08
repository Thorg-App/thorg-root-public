# PLANNER Public Output - client-sse-plan-adjust

## Status: READY_FOR_FINAL_REVIEW

## Iteration Summary

Addressed PLAN_REVIEWER feedback with one gap clarification and selective incorporation of suggestions.

---

## Feedback Disposition

### Gap Requiring Clarification (ADDRESSED)

**Wiring Gap**: Added new section "Wiring Path: Extension Host to Webview" that:
- Documents the existing `ThorgServerClient` wiring pattern as reference
- Shows exact parallel pattern for `ThorgSSEClient` wiring
- Specifies new file: `webview/thorg/context/ThorgSSEClientContext.tsx`
- Shows exact changes needed in `webview/thorg/index.tsx`
- Clarifies that `serverBaseUrl` comes from existing `InitDataProvider` - no new messages needed

### Non-Blocking Suggestions Disposition

| Suggestion | Decision | Rationale |
|------------|----------|-----------|
| Mark stale stream detection as Phase 2 | **INCORPORATED** | Aligns with KISS/Pareto. EventSource auto-reconnects, stale detection adds complexity without proven need. Section 6.6 now marked "OPTIONAL - Phase 2". |
| Add explicit export additions | **INCORPORATED** | Low effort, high clarity. Added Section 6.4 with exact exports to add to `index.ts`. |
| Add `readonly baseUrl` to interface | **INCORPORATED** | Aligns with `ThorgServerClient` pattern. Minor change, improves consistency. |
| Add unknown event type handling | **INCORPORATED** | Improves robustness. Added guard clause with `console.warn` before cast. Prevents silent failures. |

**No suggestions rejected** - all were low-cost improvements aligned with project principles.

---

## Changes Made to Plan

| Section | Change |
|---------|--------|
| NEW "Wiring Path" section | Full documentation of extension host to webview wiring |
| 6.1 Interface | Added `readonly baseUrl: ServerBaseUrl` property |
| 6.2 Wiring Module | Added unknown event type guard with warning log |
| NEW 6.4 Export Additions | Explicit export statements for `index.ts` |
| 6.5 ThorgViewVSC | Renumbered (was 6.4) |
| 6.6 Stale Detection | Renamed, marked "OPTIONAL - Phase 2" with rationale |
| 6.7 Integration Test | Renumbered (was 6.6) |
| File Structure | Added `ThorgSSEClientContext.tsx` and `index.tsx` updates |
| Acceptance Criteria | Added wiring-related criteria, struck stale detection |
| Type Safety table | Added "Unknown event type from server" row |

---

## Updated Architecture

```
Extension Host
      |
      | postMessage({ type: 'initialize', serverBaseUrl, ... })
      v
InitDataProvider (existing)
      |
      | provides initializationData.serverBaseUrl
      v
+---------------------------+    +---------------------------+
| ThorgServerClientProvider |    | ThorgSSEClientProvider    |  (NEW)
| (existing)                |    | (NEW)                     |
+---------------------------+    +---------------------------+
      |                                |
      v                                v
ThorgViewVSC receives both clients as props
```

---

## Key Files

| File | Status | Purpose |
|------|--------|---------|
| `webview/thorg/context/ThorgSSEClientContext.tsx` | NEW | Context provider for SSE client |
| `webview/thorg/index.tsx` | MODIFY | Wire SSE provider and pass to App |
| `thorg-core-shared-ts/.../ThorgSSEClient.ts` | NEW | Interface with `readonly baseUrl` |
| `thorg-core-shared-ts/.../ThorgSSEClientImpl.ts` | NEW | Implementation |
| `thorg-core-shared-ts/.../sseEventWiring.ts` | NEW | Connection utility with unknown event handling |
| `thorg-core-shared-ts/.../index.ts` | MODIFY | Add exports |
| `thorg-presentation/.../ThorgViewVSC.tsx` | MODIFY | SSE integration |
| `thorg-core-ts/.../ThorgSSEClient.integtest.ts` | NEW | Integration test |

---

## Output File

**Adjusted Plan**: `./.ai_out/client-sse-plan-adjust/06-typescript-client-adjusted.md`

Full path: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/.ai_out/client-sse-plan-adjust/06-typescript-client-adjusted.md`
