# Architecture Review: WYSIWYG Editor Server Modeling

**Document Reviewed:** `/home/nickolaykondratyev/dendron_ws/thorg-vault-private/t.int.vsc.design.WYSIWYG-editor-server-modeling.md`

**Reviewer:** Architecture Reviewer
**Date:** 2026-01-28

---

## Summary

The design proposes a server-side model layer for synchronizing state between VSCode's raw Markdown editor and Thorg's WYSIWYG editor. It follows the thin-client principle, placing logic in thorg-core while keeping clients simple.

---

## Strengths

### 1. Thin-Client Architecture (Excellent)
The design correctly places synchronization logic server-side in thorg-core, avoiding the trap of pushing complex state management to clients. This aligns with the project's `[[t.m.tenets.thin-client]]` tenet.

### 2. Whole-Document Sync Strategy (Sound Decision)
Sending the entire document instead of incremental updates is a PARETO-aligned decision:
- **Eliminates hard-to-debug cache staleness bugs**
- **Benchmarked at ~5ms P90 for 50KB docs** - negligible overhead
- **Dramatically simpler implementation** than operational transforms or CRDTs

### 3. Echo Detection Mechanism (Well-Reasoned)
The echo detection via content+timestamp caching is appropriate for the local IPC context:
- 5-second configurable window is reasonable
- Acknowledged edge case (network retry after failure) is acceptable for local IPC
- Constructor injection of duration enables fast testing

### 4. Concurrency Handling (Appropriate)
Timestamp-based stale update detection guards against out-of-order delivery without over-engineering.

### 5. Clear Component Responsibilities
```
VSCModel
+-- nativeVSCModel      (handles VSCode editor events)
+-- thorgMainWebviewModel (handles WYSIWYG editor events)
```
This separation follows SRP.

### 6. Leveraging Existing Infrastructure
- Uses existing `NoteMutator` for file writes and re-indexing
- Uses existing SSE infrastructure for push notifications
- Uses Caffeine cache (battle-tested library)

---

## Concerns

### BLOCKING: None

### MAJOR: None

### MINOR

**1. Asymmetric Echo Handling**

The design states:
> Notice that `WebviewModel` does NOT perform dropping of the event as the `ThorgWysiwyg` is expected to only send us updates WHEN it is user making changes, not when it just received an update.

This is a reasonable design decision but places a **behavioral contract on the client**. If the WYSIWYG editor mistakenly sends echoes (e.g., during future refactoring), infinite loops could occur.

**Recommendation:** Document this contract clearly in the `ThorgMainWebviewModel` interface. Consider adding a defensive log warning if suspiciously rapid updates are detected from the same source.

---

**2. Path Validation Scope Unclear**

The document mentions:
> Path validation: Validate file paths are within the vault before writing (cheap safety measure)

This is good, but clarify:
- Does this check canonical paths to prevent symlink escapes?
- What happens on validation failure - silent drop or error response?

**Recommendation:** Be explicit about validation behavior in implementation.

---

**3. Frontmatter Roundtrip Ordering**

The document states:
> We have tested YAML field serialization and the ordering of keys is expected to remain as we roundtrip YAML -> JSON -> YAML.

This is good but fragile if the YAML library changes.

**Recommendation:** Consider adding a regression test that explicitly verifies field ordering is preserved through roundtrip.

---

## Simplification Opportunities

The design is already well-aligned with PARETO principles. The whole-document approach over incremental updates is the right level of simplicity. No further simplifications recommended.

---

## Decision Points for Human Review

None required. The design makes sound trade-offs with clear rationale.

---

## Approval Status

**APPROVED**

The design is architecturally sound:
- Follows thin-client principle
- Makes PARETO-aligned trade-offs (whole-doc over incremental)
- Has clear component boundaries
- Leverages existing infrastructure
- Handles edge cases appropriately for the local IPC context

The minor concerns are documentation/defensive-coding suggestions, not blocking issues.
