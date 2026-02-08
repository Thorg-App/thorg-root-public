---
spec: "com.asgard.core.serialization.yaml.InternalYamlElementSerializerTest"
status: PASSED
total: 29
passed: 29
failed: 0
skipped: 0
---

- deserialization
  - GIVEN JSON array
    - [PASS] THEN deserializes to InternalYamlList
  - GIVEN JSON boolean
    - [PASS] THEN deserializes false to InternalYamlLiteral
    - [PASS] THEN deserializes true to InternalYamlLiteral
  - GIVEN JSON double
    - [PASS] THEN deserializes to InternalYamlLiteral with string representation
  - GIVEN JSON integer
    - [PASS] THEN deserializes to InternalYamlLiteral with string representation
  - GIVEN JSON null
    - [PASS] THEN deserializes to InternalYamlNull
  - GIVEN JSON object
    - [PASS] THEN deserializes to InternalYamlMap with literal keys
  - GIVEN JSON string
    - [PASS] THEN deserializes to InternalYamlLiteral
- key order preservation
  - GIVEN a simple map with specific key order
    - [PASS] THEN JSON roundtrip preserves key order
  - GIVEN deeply nested structure with 3+ levels
    - [PASS] THEN JSON roundtrip preserves key order at all depths
  - GIVEN map containing list containing maps
    - [PASS] THEN JSON roundtrip preserves key order in maps within lists
  - GIVEN nested maps with specific key order
    - [PASS] THEN JSON roundtrip preserves key order at all nesting levels
  - SANITY: test data would fail with unordered HashMap
    - [PASS] THEN HashMap iteration order differs from insertion order for test keys
- round-trip
  - GIVEN InternalYamlLiteral with leading-zero numeric string
    - [PASS] THEN serializes as integer (leading zeros are not preserved)
  - GIVEN InternalYamlNull
    - [PASS] THEN round-trips correctly
  - GIVEN a complex nested structure
    - [PASS] THEN serialization followed by deserialization preserves the structure
- serialization
  - GIVEN InternalYamlList
    - [PASS] THEN serializes list with mixed types
    - [PASS] THEN serializes to JSON array
  - GIVEN InternalYamlLiteral with NaN or Infinity value
    - [PASS] THEN serializes -Infinity as a JSON string (not a number)
    - [PASS] THEN serializes Infinity as a JSON string (not a number)
    - [PASS] THEN serializes NaN as a JSON string (not a number)
  - GIVEN InternalYamlLiteral with boolean value
    - [PASS] THEN serializes false to JSON boolean
    - [PASS] THEN serializes true to JSON boolean
  - GIVEN InternalYamlLiteral with decimal value
    - [PASS] THEN serializes to JSON number (Double)
  - GIVEN InternalYamlLiteral with integer value
    - [PASS] THEN serializes to JSON number (Long)
  - GIVEN InternalYamlLiteral with string value
    - [PASS] THEN serializes to JSON string
  - GIVEN InternalYamlMap
    - [PASS] THEN serializes to JSON object with string keys
  - GIVEN InternalYamlNull
    - [PASS] THEN serializes to JSON null
  - GIVEN nested structure matching the requirements example
    - [PASS] THEN serializes to natural JSON form
