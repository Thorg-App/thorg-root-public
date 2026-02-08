---
desc: "Never use blind delays, even in tests. Use await mechanisms or polling instead. Only delay to prevent tight loops in continuous operations."
---

### Blind Delays Are Hacks

A **blind delay** is when we delay for some arbitrary duration, hoping an operation completes within that time. This is a hack. We never hack.

**Why blind delays fail (even in tests):**
The required delay varies between executions. Over time, delays grow longer to compensate, slowing down everything—especially tests.

### Solution: Use Await or Event-Driven Mechanisms

ThorgKernel provides proper await methods:
```kt
interface ThorgKernel {
  fun awaitZeroOutstandingEventsNoMinDelay(timeout: Duration)
}
```

This waits exactly as long as needed—no more, no less.

### Kotlin Awaitable Constructs

Look up these anchor points in notes, that are useful for eliminating delays:
- **[CountingLatch](thorg://notes/jhdd3jcctktsh63i1e7yc7z)** - Reusable latch tracking outstanding operations; multiple coroutines can await until it reaches 0
- **[FlagLatch](thorg://notes/povqsm2l8xp7fyxjm3ojbur)** - Thread-safe boolean flag supporting suspension until true

### Fallback: Tight Polling Loop

When proper await mechanisms aren't available, use **tight delays with polling**:
- Small delay (~10-50ms)
- Check if desired state is reached
- Repeat until condition met or timeout

In Kotlin look for `com.asgard.testTools.awaitility.AsgardAwaitility` that helps creation of such tight loops in declarative manner for tests.

In Typescript, you can use https://www.npmjs.com/package/p-wait-for library.

### When Delays Are Acceptable

Delays are appropriate only to prevent CPU spinning in continuous background loops. Use small delays (e.g., 10ms) in never-ending worker loops.

### Conclusion

Never use blind delays. Always prefer: await mechanisms → event triggers → tight polling → only then consider delays for CPU throttling.