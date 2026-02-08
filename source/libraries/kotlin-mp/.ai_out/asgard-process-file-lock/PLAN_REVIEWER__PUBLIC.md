# PLAN REVIEWER Public Context

## Review Verdict: NEEDS REVISION

The implementation plan for `AsgardProcessFileLock` is technically sound in its core design but requires significant revision before implementation.

## Summary of Issues

### 3 BLOCKING ISSUES (Must Fix):
1. **Log-and-Throw Violation**: `acquire()` logs before throwing exception, violating project principle from `/ai_input/memory/deep/dont_log_and_throw.md`
2. **Missing Parent Directory Creation**: `FileChannel.open()` will fail with `NoSuchFileException` if parent directory doesn't exist
3. **Impractical Test Strategy**: Using `kotlin -e` won't work in CI/CD environments and is extremely slow

### 3 IMPORTANT ISSUES (Strongly Recommended):
4. Resource leak risk in `acquire()` if `tryLock()` throws
5. Inconsistent logging pattern in `release()`
6. Missing test coverage for resource cleanup on failure

## Key Recommendations

### For Blocking Issue #1 (Log-and-Throw):
Remove `out.info("acquiring_file_lock", ...)` before the operation. Only log on **successful** acquisition. Let exceptions bubble up without logging.

### For Blocking Issue #2 (Parent Directory):
Add parent directory creation before `FileChannel.open()`:
```kotlin
val parentDir = javaPath.parent
if (parentDir != null && !Files.exists(parentDir)) {
  Files.createDirectories(parentDir)
}
```

### For Blocking Issue #3 (Test Strategy):
Replace `kotlin -e` approach with a compiled test helper class that can be invoked via `java -cp`. This works in all environments and is fast.

### For Issue #4 (Resource Leak):
Wrap `channel.tryLock()` in try-catch to ensure channel is closed on any exception, not just when lock is null.

## Strengths of the Plan
- Correct use of `FileChannel.tryLock()` for OS-level locking
- Proper thread-safety with Mutex
- Idempotent operations (acquire/release)
- Correct exception hierarchy (NonRetryableException)
- Good module organization (commonMain/jvmMain/jvmTest)
- Appropriate ValType usage

## Estimated Revision Time
2-3 hours to address all blocking and important issues.

## Next Steps
Planner should revise the plan addressing the 3 blocking issues at minimum, preferably also the 3 important issues. The core design does not need to change - just implementation details and test approach.

Full review at: `./.ai_out/asgard-process-file-lock/PLAN_REVIEW.md`
