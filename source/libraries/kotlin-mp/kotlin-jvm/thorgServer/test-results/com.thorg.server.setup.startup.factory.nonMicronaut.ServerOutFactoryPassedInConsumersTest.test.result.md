---
spec: "com.thorg.server.setup.startup.factory.nonMicronaut.ServerOutFactoryPassedInConsumersTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- ServerOutFactory passedInOutConsumers
  - [PASS] WHEN OutConsumer passed to ServerOutFactory THEN it receives logged messages
  - [PASS] WHEN multiple OutConsumers passed THEN all receive logged messages
  - [PASS] WHEN no OutConsumers passed THEN factory still works
