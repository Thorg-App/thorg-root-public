---
spec: "com.thorg.core.git.conflict.NoteFrontMatterMergerTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- GIVEN conflicting non-updated key
  - WHEN combine
    - [PASS] THEN throws AsgardGitCouldNotResolveConflictsException
- GIVEN conflicting updated key with equal numeric values
  - WHEN combine
    - [PASS] THEN uses either value (both are equivalent)
- GIVEN conflicting updated key with non-numeric values
  - WHEN combine
    - [PASS] THEN throws AsgardGitCouldNotResolveConflictsException
- GIVEN conflicting updated key with ours > theirs
  - WHEN combine
    - [PASS] THEN uses ours value (larger timestamp)
- GIVEN conflicting updated key with theirs > ours
  - WHEN combine
    - [PASS] THEN uses theirs value (larger timestamp)
- GIVEN identical ours and theirs
  - WHEN combine
    - [PASS] THEN returns same map values
- GIVEN key only in ours
  - WHEN combine
    - [PASS] THEN uses ours value for the unique key
- GIVEN key only in theirs
  - WHEN combine
    - [PASS] THEN uses theirs value for the unique key
