---
spec: "com.asgard.core.serialization.KotlinTimeInstantSerializerTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- deserialization
  - [PASS] deserializes ISO-8601 string with nanoseconds
  - [PASS] deserializes ISO-8601 string with positive offset to instant
  - [PASS] deserializes epoch ISO-8601 string to instant
  - [PASS] deserializes recent timestamp
- round-trip serialization
  - [PASS] preserves epoch instant through round-trip
  - [PASS] preserves instant through serialization and deserialization
- serialization
  - [PASS] serializes epoch instant to ISO-8601 string
  - [PASS] serializes instant with nanoseconds
  - [PASS] serializes instant with positive offset to ISO-8601 string
  - [PASS] serializes recent timestamp
