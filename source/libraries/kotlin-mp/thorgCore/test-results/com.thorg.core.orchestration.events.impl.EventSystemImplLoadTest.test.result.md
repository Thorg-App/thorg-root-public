---
spec: "com.thorg.core.orchestration.events.impl.EventSystemImplLoadTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- EventSystemImplLoadTest
  - [PASS] Test emission and processing of events for Config(howManyEvents=2000, howManySenderTasks=50, delayOnEachEventProcessing=1ms, timeout=Timeout(forEmission=1s, forProcessing=4s))
  - [PASS] Test emission and processing of events for Config(howManyEvents=20000, howManySenderTasks=50, delayOnEachEventProcessing=null, timeout=Timeout(forEmission=1s, forProcessing=3s))
