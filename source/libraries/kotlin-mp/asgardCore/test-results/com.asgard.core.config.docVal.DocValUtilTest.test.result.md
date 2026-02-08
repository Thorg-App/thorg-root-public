---
spec: "com.asgard.core.config.docVal.DocValUtilTest"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- DocValUtil
  - constants
    - [PASS] should have correct DOC_FORMAT_FIELD value
    - [PASS] should have correct DOC_SUFFIX value
    - [PASS] should have correct TOP_LEVEL_DOC_FIELD value
  - docFieldName
    - [PASS] should append doc suffix to field name
    - [PASS] should work with empty string
  - extract
    - [PASS] should extract a valid DocVal from a map
    - [PASS] should throw exception when doc field is missing
    - [PASS] should throw exception when doc field is not a string
    - [PASS] should throw exception when field is missing
  - round-trip
    - [PASS] should maintain data through toMap-extract cycle
  - toMap
    - [PASS] should convert DocVal to map with field and doc field
    - [PASS] should handle empty value
