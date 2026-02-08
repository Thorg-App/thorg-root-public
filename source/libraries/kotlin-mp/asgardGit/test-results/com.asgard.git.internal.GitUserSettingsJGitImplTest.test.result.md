---
spec: "com.asgard.git.internal.GitUserSettingsJGitImplTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- GitUserSettingsJGitImpl
  - WHEN calling both methods
    - [PASS] THEN should be able to call them independently
  - WHEN getting user email
    - [PASS] THEN should handle empty/blank config gracefully
    - [PASS] THEN should handle missing config gracefully
  - WHEN getting user name
    - [PASS] THEN should handle missing config gracefully
