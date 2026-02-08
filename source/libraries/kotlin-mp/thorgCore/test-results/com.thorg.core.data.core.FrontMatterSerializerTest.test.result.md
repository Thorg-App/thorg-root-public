---
spec: "com.thorg.core.data.core.FrontMatterSerializerTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- FrontMatter deserialization
  - GIVEN JSON object with typed values
    - [PASS] THEN deserializes to FrontMatter with InternalYamlLiteral values
  - GIVEN empty JSON object
    - [PASS] THEN deserializes to empty FrontMatter
- FrontMatter round-trip
  - GIVEN FrontMatter with representative note content
    - [PASS] THEN serialization followed by deserialization preserves the structure
- FrontMatter serialization
  - GIVEN FrontMatter with nested structures
    - [PASS] THEN serializes nested maps and lists
  - GIVEN FrontMatter with simple key-value pairs
    - [PASS] THEN serializes to natural JSON object
  - GIVEN FrontMatter with typed values
    - [PASS] THEN serializes numbers and booleans as native JSON types
  - GIVEN empty FrontMatter
    - [PASS] THEN serializes to empty JSON object
