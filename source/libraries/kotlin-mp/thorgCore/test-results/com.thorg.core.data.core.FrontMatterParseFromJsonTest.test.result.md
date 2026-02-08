---
spec: "com.thorg.core.data.core.FrontMatterParseFromJsonTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- FrontMatter.parseFromJson
  - GIVEN JSON array instead of object
    - [PASS] THEN throws IllegalArgumentException
  - GIVEN JSON primitive instead of object
    - [PASS] THEN throws IllegalArgumentException
  - GIVEN empty JSON object
    - [PASS] THEN parses to empty FrontMatter
  - GIVEN valid JSON object
    - [PASS] THEN parses to FrontMatter with correct data
