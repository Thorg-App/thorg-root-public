# PidFileLockingVerifierIntegTest - Implementation Notes (Private)

## Implementation Process

### 1. Research Phase
- Examined reference implementation: `AsgardProcessFileLockIntegTest`
- Studied `PidFileLockingVerifier` to understand:
  - It wraps `PidWritingProcessFileLock`
  - Converts `AsgardFileLockAlreadyHeldException` to `PidFileAlreadyHeldByAnotherProcess`
  - Has `hasVerified` property that delegates to `pidWritingProcessFileLock.isHeld`
- Reviewed `PidWritingProcessFileLock` to understand it uses `AsgardProcessFileLockImpl` internally
- Found existing (but empty) test file already created at target location

### 2. Pattern Adoption
Directly copied proven patterns from `AsgardProcessFileLockIntegTest`:
- Subprocess management with kotlin -e
- Lock acquisition signaling via "LOCK_ACQUIRED"
- Error handling for subprocess failures
- Helper function structure in companion object

### 3. Test Scope Decisions

**Why two test cases:**
1. Cross-process failure case (primary requirement)
2. Success case for completeness

**What was NOT tested:**
- Multiple acquire calls (already tested in `PidWritingProcessFileLockIntegTest`)
- PID file content verification (already tested in `PidWritingProcessFileLockIntegTest`)
- Release behavior (already tested at lower level)

The test focuses on the verifier's unique responsibility: converting the underlying exception to the domain-specific `PidFileAlreadyHeldByAnotherProcess`.

### 4. Code Reuse Strategy

Companion object helper functions are nearly identical to `AsgardProcessFileLockIntegTest`:
- `requireKotlinAvailable()`: Exact copy
- `runKotlinScript()`: Exact copy
- `createLockScript()`: Exact copy
- `waitForLockAcquired()`: Exact copy

This is acceptable because:
- The functions are test utilities, not production code
- They're self-contained and tested by use
- Extracting to shared test utilities would add complexity for marginal benefit
- The pattern is well-established and stable

### 5. Minor Adjustments from Reference

- File extension: `.lock` → `.pid` (semantically correct for PID files)
- Test names: Adjusted to reflect verifier behavior
- Lock path function placed before first use (better readability)
- Added second test case for success scenario

## Testing Strategy

### Cross-Process Test
The critical test verifies that when another process holds the lock:
1. Subprocess acquires lock and signals readiness
2. Our verifier attempts to acquire
3. Gets `AsgardFileLockAlreadyHeldException` from `PidWritingProcessFileLock`
4. Converts to `PidFileAlreadyHeldByAnotherProcess` (verifier's responsibility)
5. `hasVerified` remains false

### Success Test
Simple happy path:
1. No other process holds lock
2. Verifier acquires successfully
3. `hasVerified` returns true

## Notes on Subprocess Management

The subprocess approach is necessary because:
- File locks are OS-level constructs
- Java's FileChannel.tryLock() uses actual OS locks (fcntl on POSIX)
- Can't simulate cross-process behavior within a single JVM
- The kotlin CLI provides an easy way to spawn a Kotlin process

## Potential Issues and Mitigation

1. **Kotlin CLI not available**: Mitigated by `requireKotlinAvailable()` check
2. **Subprocess hangs**: Mitigated by 30-second timeout in subprocess and forcible termination in finally block
3. **Port conflicts**: N/A, using file locks not network
4. **Test isolation**: Each test uses unique file path via UUID-based tmpTestDir()
5. **Resource leaks**: Mitigated by .use blocks and try/finally cleanup

## Future Considerations

If more tests need subprocess lock holders, could extract to shared test utility. Current duplication is acceptable given:
- Only 2 test classes need this (AsgardProcessFileLockIntegTest and this one)
- Pattern is stable and unlikely to change
- Each test class can evolve independently
