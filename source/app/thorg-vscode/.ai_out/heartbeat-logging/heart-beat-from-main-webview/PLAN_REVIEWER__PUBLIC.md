# Plan Review: Heartbeat Logging Implementation

## Executive Summary

The plan is well-structured, follows proper layer constraints, and applies KISS appropriately. The phased approach is logical and the testing strategy is adequate. Only minor clarifications and one concern about log value types need addressing before implementation.

**Verdict: APPROVE WITH MINOR REVISIONS**

---

## Overall Assessment

| Criterion | Status | Notes |
|-----------|--------|-------|
| Architecture fit | PASS | Correct layer placement (core-shared-ts for logic, presentation for hook) |
| KISS compliance | PASS | Simple design, no over-engineering |
| SRP compliance | PASS | Heartbeat class has single responsibility |
| DRY compliance | PASS | Hook abstracts lifecycle management |
| Testability | PASS | Fake timers approach is correct |

---

## Critical Issues (BLOCKERS)

None.

---

## Important Concerns

### 1. ValType Selection Needs Clarification

**Issue**: The plan proposes `ValType.TIMESTAMP` and `ValType.COMPONENT_NAME` which do not exist.

**Analysis**: After reviewing `thorg-core-shared-ts/src/core/logging/data/ValType.ts`:
- `ValType.EPOCH_MILLIS` exists and is appropriate for timestamps
- No component name type exists

**Recommendation**:
- Use `ValType.EPOCH_MILLIS` for the timestamp (use `Date.now()` not ISO string)
- For component name: Either add a new `ValType.COMPONENT_NAME` (USER_AGNOSTIC) or consider if the log message itself can identify the source via the `Out` instance's class name (set during `getOutForClass`)

**Note**: If the `Out` instance already embeds the class name in logs (via `getOutForClass('ThorgMainWebview')`), you may not need a separate component name `Val` at all. Verify this before adding complexity.

---

## Suggestions

### 1. Consider Simplifying Log Output (SUGGESTION)

The current proposal:
```typescript
out.infoNoWaiting('Heartbeat',
  new Val(ValType.TIMESTAMP, new Date().toISOString()),
  new Val(ValType.COMPONENT_NAME, componentName)
);
```

If `Out` already includes class context from `getOutForClass()`, consider:
```typescript
out.infoNoWaiting('Heartbeat',
  new Val(ValType.EPOCH_MILLIS, Date.now())
);
```

This is simpler and the component name comes from the `Out` instance. **Check how `Out` formats logs before deciding.**

### 2. Minor: Test Scenario for Multiple Start Calls (SUGGESTION)

Consider adding a test:
- GIVEN a heartbeat is already started WHEN start is called again THEN [expected behavior - no-op or error?]

This prevents accidental double-start scenarios.

### 3. Minor: Hooks Directory Creation (SUGGESTION)

The plan mentions creating `thorg-presentation/src/hooks/index.ts`. Confirm this is the desired pattern since `thorg-presentation` currently does not have a hooks directory. Consider if the hook should live closer to where it is used (e.g., in the component folder) if this is the only hook planned.

---

## Answers to Open Questions

### Q1: ValType for timestamp
**Answer**: Use `ValType.EPOCH_MILLIS` with `Date.now()`. It already exists and is semantically correct.

### Q2: Keep mount log?
**Answer**: Agree with recommendation. Keep the mount log - it confirms immediate startup; heartbeat confirms ongoing health. Different purposes.

### Q3: Heartbeat interval configurability
**Answer**: Agree with recommendation. Hardcoded 1 minute is KISS-compliant. Configurability can be added later if needed.

---

## Strengths

1. **Correct layering**: `Heartbeat` in `thorg-core-shared-ts` (NodeJS-free), hook in `thorg-presentation` (React-specific) is exactly right.

2. **Proper lifecycle management**: Using `Disposable` interface and cleanup in `useEffect` follows established patterns.

3. **Good test strategy**: Fake timers for deterministic testing is the correct approach.

4. **Phased implementation**: Logical progression with clear dependencies.

5. **KISS applied well**: No unnecessary configurability, no premature abstraction.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required before implementation**:
1. Clarify ValType usage - use `EPOCH_MILLIS` or add new types if justified
2. Verify if `Out` instance already includes class name in log output

**Optional improvements**:
- Consider test case for double-start scenario
- Decide on hooks directory placement

---

## File References

Relevant files analyzed during review:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/logging/data/ValType.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/logging/Out.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/util/lifecycle/Disposable.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.tsx`
