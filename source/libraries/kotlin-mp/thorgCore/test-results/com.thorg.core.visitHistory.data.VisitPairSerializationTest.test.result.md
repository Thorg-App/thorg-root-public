---
spec: "com.thorg.core.visitHistory.data.VisitPairSerializationTest"
status: PASSED
total: 19
passed: 19
failed: 0
skipped: 0
---

- VisitPair.compactSerialized()
  - [PASS] GIVEN large values THEN serializes without overflow
  - [PASS] GIVEN typical values THEN serializes to focusTimestamp:duration format
  - [PASS] GIVEN zero duration THEN serializes correctly
- VisitPair.uncompactDeserialize()
  - GIVEN invalid input
    - [PASS] THEN throws on blank string
    - [PASS] THEN throws on empty duration
    - [PASS] THEN throws on empty focus timestamp
    - [PASS] THEN throws on empty string
    - [PASS] THEN throws on missing colon
    - [PASS] THEN throws on multiple colons
    - [PASS] THEN throws on negative duration
    - [PASS] THEN throws on negative focus timestamp
    - [PASS] THEN throws on non-numeric duration
    - [PASS] THEN throws on non-numeric focus timestamp
  - GIVEN valid input
    - [PASS] THEN deserializes to correct VisitPair
    - [PASS] THEN handles large values
    - [PASS] THEN handles zero duration
- round-trip serialization
  - [PASS] GIVEN VisitPair WHEN serialized and deserialized THEN equals original
  - [PASS] GIVEN edge case values WHEN serialized and deserialized THEN equals original
  - [PASS] GIVEN zero duration WHEN serialized and deserialized THEN equals original
