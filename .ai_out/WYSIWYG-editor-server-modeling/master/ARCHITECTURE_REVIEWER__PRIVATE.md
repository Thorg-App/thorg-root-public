# Architecture Review - Private Notes

## Review Context

Reviewed the WYSIWYG editor server modeling design for synchronizing state between VSCode raw Markdown editor and Thorg's WYSIWYG editor.

## Key Analysis Points

### 1. Thin-Client Compliance
Verified this follows existing patterns:
- `KernelInternalAPI` already exists at `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/KernelInternalAPI.kt`
- The design correctly proposes adding VSCModel as part of this layer
- This is consistent with existing architecture

### 2. SSE Infrastructure
Existing SSE infrastructure at:
- `ThorgMainWebviewSseController.kt` - already exists for the main webview
- `SseInternalEventBridge.kt` - bridges kernel events to SSE
- The design can leverage this existing infrastructure

### 3. NoteMutator Integration
`NoteMutator` interface at `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/NoteMutator.kt` already handles:
- File writes
- Event triggering via `EventStrategy`
- This is the right integration point

### 4. Whole-Document vs Incremental
This was the key architectural decision to evaluate:
- **Incremental (OT/CRDT):** Much higher complexity, prone to synchronization bugs
- **Whole-document:** Simpler, benchmarked acceptable performance

Given:
- Local IPC (not network)
- Typical doc sizes
- 5ms P90 benchmark for 50KB

The whole-document approach is clearly the right PARETO choice.

### 5. Echo Detection
The 5-second window approach is simpler than alternatives like:
- Vector clocks
- Sequence numbers
- Lamport timestamps

For local IPC with reliable delivery, the simpler approach is appropriate.

### 6. Asymmetric Echo Handling Concern
I flagged this as MINOR because:
- The design explicitly acknowledges the asymmetry
- The WYSIWYG editor is Thorg-controlled (not third-party)
- Adding defensive logging would be cheap insurance

### 7. Items NOT Flagged (intentionally)
- No concerns about SSE vs WebSocket choice - design references existing benchmark
- No concerns about Caffeine cache - battle-tested library
- No concerns about controller package structure - follows existing patterns
- No concerns about UTF-8 encoding - standard choice

## Summary
This is a well-thought-out design that makes appropriate trade-offs. Approved without conditions.
