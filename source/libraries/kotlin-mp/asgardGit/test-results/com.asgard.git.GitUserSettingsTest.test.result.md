---
spec: "com.asgard.git.GitUserSettingsTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- GitUserSettings
  - WHEN calling multiple times
    - [PASS] THEN should return consistent results
  - WHEN getting user email
    - [PASS] THEN should return a string or null without throwing
  - WHEN getting user name
    - [PASS] THEN should return a string or null without throwing
