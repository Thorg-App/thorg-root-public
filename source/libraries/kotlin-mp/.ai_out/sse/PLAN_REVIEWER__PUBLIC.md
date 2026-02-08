# Plan Review: Phase 6 - TypeScript SSE Client (v2)

## Executive Summary

The revised plan adequately addresses all blocking issues from the v1 review. The critical B-1 blocker has been verified - SSE types ARE present in the Kotlin/JS build output, and the fix is a simple copy task. The TypeScript literal type approach for MC-1 is idiomatic and the outFactory decision (MC-3) follows YAGNI appropriately. **Recommend approval for implementation.**

---

## Critical Issues (BLOCKERS)

None remaining.

### B-1 RESOLVED: Kotlin/JS SSE Types Are Exported

**Verification performed:** Examined build output directly at:
```
/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCoreShared/build/compileSync/js/main/productionExecutable/kotlin/ThorgKotlinMP-thorgCoreShared.d.ts
```

**Types confirmed present in `com.thorg.core.shared.sse` namespace:**
- `NoteInFocusSseEvent` - class with eventId, timestampMillis, noteId, previousNoteId, eventType
- `SseEvent` - interface with eventId, timestampMillis, eventType
- `SseEventId` - class with serverStartTimeMillis, streamName, sequenceNum
- `SseEventTypes` - object with `NOTE_IN_FOCUS` getter returning `string`
- `SseStreamId` - abstract class with `ThorgMainWebview` static

**Root cause of v1 issue:** The VSCode extension's `kotlin-libs/` folder was out of sync with the build output. Running `./gradlew copyKotlinJsLibsToVsc` resolves this.

Phase 6.0 is now correctly scoped as a simple copy task with verification step.

---

## Major Concerns

None remaining.

### MC-1 ADDRESSED: TypeScript Literal Types Approach

**Verification:** The d.ts confirms `SseEventTypes.NOTE_IN_FOCUS` returns `string` (not a literal type):
```typescript
const SseEventTypes: {
    get NOTE_IN_FOCUS(): string;
};
```

**PLANNER's solution is correct:** Define TypeScript-side constants with `as const`:
```typescript
export const SseEventTypeValues = {
  NOTE_IN_FOCUS: 'noteInFocus',
} as const;
```

This is idiomatic TypeScript for computed property keys requiring literal types.

### MC-3 ADDRESSED: outFactory Decision Documented

No `outFactory` prop included, with clear rationale:
- YAGNI principle applied correctly
- Browser context uses `console` naturally for SSE errors
- Can be added later if structured logging is needed

---

## Minor Suggestions

### Implementation Note: String Value Synchronization

Add a runtime assertion in the integration test to verify TypeScript constants match Kotlin values:

```typescript
// In integration test setup
import { com } from 'ThorgKotlinMP-thorgCoreShared';
import { SseEventTypeValues } from './ThorgSSEClient';

expect(SseEventTypeValues.NOTE_IN_FOCUS)
  .toBe(com.thorg.core.shared.sse.SseEventTypes.NOTE_IN_FOCUS);
```

This catches any drift between TypeScript constants and Kotlin values at test time. Non-blocking - can be addressed during Phase 6.7 implementation.

---

## Simplification Opportunities (PARETO)

None identified. The plan is already appropriately scoped:
- Context provider follows established pattern
- Deferred features (stale stream detection, error UI) are correctly noted as future work
- No over-engineering detected

---

## Strengths

1. **Clear Phase Dependencies:** The dependency graph (Section 9) makes implementation order unambiguous. Phase 6.7 can run in parallel with 6.4-6.6.

2. **Explicit Provider Nesting:** The provider tree structure is documented verbatim with exact component hierarchy, eliminating ambiguity.

3. **No Blind Delays:** The `waitForCondition` polling pattern follows project standards per deep memory `dont_use_blind_delays.md`.

4. **Graceful Error Handling:** Unknown events logged but not thrown - correct for SSE resilience with EventSource auto-reconnect.

5. **Verification Steps:** Each phase includes concrete verification criteria (grep commands, compile checks, test assertions).

6. **YAGNI Applied:** Deferred features explicitly noted: stale stream detection (Phase 2), error UI handling, Zustand state management.

7. **Test Naming Corrected:** Renamed to `ThorgSSEClient.eventDelivery.integtest.ts` matching existing pattern.

---

## Verdict

- [x] **APPROVED**
- [ ] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Implementation may proceed.** The single implementation note (string value synchronization test) is non-blocking and can be addressed during Phase 6.7.

---

**Reviewed:** 2026-01-20
**Plan Version:** v2
**Iteration:** 2 (Final)
**Reviewer:** PLAN_REVIEWER
