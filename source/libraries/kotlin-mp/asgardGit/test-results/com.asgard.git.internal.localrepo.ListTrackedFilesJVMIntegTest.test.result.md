---
spec: "com.asgard.git.internal.localrepo.ListTrackedFilesJVMIntegTest"
status: PASSED
total: 18
passed: 18
failed: 0
skipped: 0
---

- listTrackedFiles
  - GIVEN empty repo with no commits
    - WHEN listTrackedFiles(withSubmoduleFiles = false) is called
      - [PASS] THEN returns empty list
  - GIVEN parent repo with multiple submodules
    - WHEN listTrackedFiles(withSubmoduleFiles = true) is called
      - [PASS] THEN includes parent.txt
      - [PASS] THEN includes sub1/child1.txt
      - [PASS] THEN includes sub2/child2.txt
      - [PASS] THEN returns files from parent and both submodules
  - GIVEN parent repo with single initialized submodule
    - WHEN listTrackedFiles(withSubmoduleFiles = false) is called
      - [PASS] THEN does NOT include any submodule files
      - [PASS] THEN includes .gitmodules
      - [PASS] THEN includes parent.txt
      - [PASS] THEN returns only parent files (including .gitmodules)
    - WHEN listTrackedFiles(withSubmoduleFiles = true) is called
      - [PASS] THEN includes .gitmodules
      - [PASS] THEN includes parent.txt
      - [PASS] THEN includes submodule-b/child.txt
      - [PASS] THEN returns paths from both parent and submodule (including .gitmodules)
  - GIVEN repo with tracked files and no submodules
    - WHEN listTrackedFiles(withSubmoduleFiles = false) is called
      - [PASS] THEN all paths are absolute
      - [PASS] THEN returns exactly 2 paths
      - [PASS] THEN returns path ending with a.txt
      - [PASS] THEN returns path ending with dir/b.txt
  - GIVEN repo with uninitialized submodule
    - WHEN listTrackedFiles(withSubmoduleFiles = true) is called without initialization
      - [PASS] THEN throws exception indicating submodule paths mismatch
