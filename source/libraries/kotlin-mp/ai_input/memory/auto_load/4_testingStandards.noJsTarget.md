Testing standards for packages targeting JVM only. No JS target. 

**NOT for "...Shared", NOT for **...NodeJS** packages.** 


### Test Structure

**Use Kotest DescribeSpec** with GIVEN/WHEN/THEN pattern.

- **Unit tests**: Extend `AsgardDescribeSpec`
- New tests should be placed within `jvmTest`.
- **Integration tests**: IF its ThorgKernel related integ test THEN Extend `ThorgKernelDescribeSpec` (provides `kernel`
  property of type `ThorgKernelForTests`, and does kernel initialization & cleanup)
    - ThorgKernelForTests has `TestNoteFactory`
        - `TestNoteFactory` is useful for test note creation.
    - Note if you modify/create notes then call `kernel.awaitZeroOutstandingEventsWithoutDelay()` to ensure all events are
      processed prior to assertions.
- `delay` MUST not be used for synchronization. Instead, use sync primitives like `CountDownLatch`, `CountingLatch`,
  `CompletableDeferred`.

### Integration Test Configuration

Always guard integration tests:

```kotlin
@OptIn(ExperimentalKotest::class)
class MyIntegrationTest : ThorgKernelDescribeSpec({
  describe("integration test").config(enabledIf = { isIntegTestEnabled() }) {
    // test logic
  }
})
```
