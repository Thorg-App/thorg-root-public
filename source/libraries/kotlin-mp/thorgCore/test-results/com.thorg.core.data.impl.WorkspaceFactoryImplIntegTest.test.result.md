---
spec: "com.thorg.core.data.impl.WorkspaceFactoryImplIntegTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- instantiateUnparsedWorkspace
  - check vault parsing
    - check selfContainedVault1
      - check note file names
        - [PASS] Verify names of files
        - [PASS] should have 2 notes + root note
      - [PASS] expected selfContainedVault1 directory
      - [PASS] expected selfContainedVault1 name
    - check simpleVault1
      - check note file names
        - [PASS] Verify names of files
        - [PASS] should have 3 notes
      - [PASS] expected simpleVault1 directory
      - [PASS] expected simpleVault1 name
    - [PASS] should have 2 vaults
  - [PASS] should return a Workspace
