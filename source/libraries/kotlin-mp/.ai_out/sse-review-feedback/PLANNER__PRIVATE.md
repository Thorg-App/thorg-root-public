# PLANNER Private Notes - SSE Review Feedback

## Status
- Phase: FINALIZED
- Date: 2026-01-21
- Iteration: 2 (post-review)

## Review Outcome

All four phases approved to proceed after human provided justification:

| Phase | Status | Human Direction |
|-------|--------|-----------------|
| 1 (Rename) | APPROVED | As-is |
| 2 (Documentation) | APPROVED | As-is, consider reference comment in SseFluxBuilder |
| 3 (OCP) | APPROVED | Markdown change events coming soon - justifies abstraction |
| 4 (DRY) | APPROVED | Move logging to SseFluxBuilder for consistency |

## Key Decisions Made

### Feedback Item 1: Naming
- Straightforward rename task
- Affects: `SseEvent.kt`, `NoteInFocusSseEvent.kt`, and all implementors of `SseEvent` interface
- Also need to update `SseFluxBuilder.kt` and `SseInternalEventBridge.kt` which use `timestampMillis`
- SUGGESTION: Use Serena's `rename_symbol` tool if available for safety

### Feedback Item 2: Flux vs Flow Documentation
- Reason: Micronaut SSE returns `Flux<Event<T>>` - this is Micronaut's API design choice
- Could use `kotlinx-coroutines-reactor` but adds complexity for no benefit in this localhost single-client scenario
- Key points to document:
  1. Micronaut's SSE API requires Reactor Flux
  2. No benefit to converting to/from Flow for this use case
  3. directBestEffort sink is appropriate for localhost single-client
- ADDED: Reference comment in `SseFluxBuilder` pointing to `SseEventBroadcaster` docs

### Feedback Item 3: OCP Refactoring
- **JUSTIFIED**: Human confirmed markdown change events are planned for near-term
- This satisfies the reviewer's question about whether OCP pattern is warranted
- Selected approach: Handler-based registration
  - Create `SseEventTranslator<E: Event>` interface
  - Each handler knows which Event type it handles and which streams to target
  - `SseInternalEventBridge` becomes a coordinator that routes to registered handlers
- **MUST ADD**: Code comment explaining WHY this pattern is used (upcoming event types)

### Feedback Item 4: DRY Controllers
- **CONFIRMED**: Human wants logging moved to `SseFluxBuilder` for consistency
- Controllers differ only in:
  - Controller path annotation
  - STREAM_ID constant
- Cannot use suspend on SSE endpoints because return type is `Flux<Event<SseEvent>>` (Reactor type)
- Keep the "Why not suspend" comment in controllers

## Files to Modify Summary

1. `thorgCoreShared/.../sse/SseEvent.kt` - rename property
2. `thorgCoreShared/.../sse/NoteInFocusSseEvent.kt` - rename property
3. `thorgCoreShared/.../sse/SseConnectedEvent.kt` - rename property
4. `thorgCoreShared/.../sse/SseErrorEvent.kt` - rename property
5. `thorgCoreShared/.../sse/SseHeartbeatEvent.kt` - rename property
6. `kotlin-jvm/thorgServer/.../sse/SseEventBroadcaster.kt` - add documentation
7. `kotlin-jvm/thorgServer/.../sse/SseInternalEventBridge.kt` - refactor for OCP
8. `kotlin-jvm/thorgServer/.../controller/sse/ThorgExtHostSseController.kt` - DRY
9. `kotlin-jvm/thorgServer/.../controller/sse/ThorgMainWebviewSseController.kt` - DRY
10. `kotlin-jvm/thorgServer/.../sse/SseFluxBuilder.kt` - update for renamed field, add logging, add reference comment
11. NEW: `kotlin-jvm/thorgServer/.../sse/SseEventTranslator.kt` - OCP interface
12. NEW: `kotlin-jvm/thorgServer/.../sse/FocusedNoteChangedSseTranslator.kt` - first handler

## Implementation Notes for Each Phase

### Phase 1 Implementation Notes
- Consider using Serena `rename_symbol` for safer refactoring
- Manual fallback: find-replace with verification

### Phase 2 Implementation Notes
- Add KDoc to `SseEventBroadcaster`
- Add one-liner reference comment in `SseFluxBuilder`: `// See SseEventBroadcaster KDoc for rationale on Flux vs Flow choice`

### Phase 3 Implementation Notes
- Add WHY comment to `SseEventTranslator` or `SseInternalEventBridge`:
  ```
  Design Note: Using translator pattern for OCP compliance.
  Justified by planned additions: markdown content change events (and potentially others).
  ```
- The `@Suppress("UNCHECKED_CAST")` in bridge is acceptable (type safety ensured by registration)

### Phase 4 Implementation Notes
- Move logging from controllers into `SseFluxBuilder.build()`
- Keep WHY comment about non-suspend in controllers
- Controllers become very minimal after this change

## Ready for Implementation
Plan is FINALIZED and ready for implementation handoff.
