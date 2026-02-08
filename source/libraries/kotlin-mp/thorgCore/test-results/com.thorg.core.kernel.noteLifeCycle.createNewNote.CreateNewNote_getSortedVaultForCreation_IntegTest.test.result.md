---
spec: "com.thorg.core.kernel.noteLifeCycle.createNewNote.CreateNewNote_getSortedVaultForCreation_IntegTest"
status: PASSED
total: 17
passed: 17
failed: 0
skipped: 0
---

- GIVEN 2 vaults
  - ANCESTOR_TEST_CLEAN_SEPARATION: When a new note does not have a parent but has ancestors in a single vault
    - WHEN we create new descendent note
      - EVEN WHEN another ancestor had the last visit
        - [PASS] The vault of our ancestor should come out on top
  - ANCESTOR_TEST_MULTI_ANCESTOR_AT_DIFFERENT_LEVELS:
    - EVEN when ancestor further up had the last visit
      - [PASS] The vault of the closer ancestor should come out on top
  - ANCESTOR_TEST_MULTI_ANCESTOR_AT_SAME_LEVEL: When a new note does not have a parent but has multiple ancestors in different vaults at the same level
    - WHEN ancestor from vault1 had last visit
      - [PASS] THEN vault-1 comes out on top
    - WHEN ancestor from vault2 had last visit
      - [PASS] THEN vault-2 comes out on top
  - NO_PARENT_TEST: WHEN new note does NOT have a parent
    - AND note from vault-1 is had last visit
      - BUT note from vault-2 had FOCUS event without recorded visit
        - [PASS] THEN vault-2 comes out on top
      - [PASS] Size of vaults should match
      - [PASS] THEN vault-1 comes out on top
    - AND note from vault-2 is had last visit
      - [PASS] Size of vaults should match
      - [PASS] THEN vault-2 comes out on top
  - PARENT_TEST__CLEAN_SEPARATION: WHEN new note does have a parent in vault-1
    - WHEN note from vault-1 had last visit
      - [PASS] Size of vaults should match
      - [PASS] THEN vault-1 comes out on top
    - WHEN note from vault-2 had last visit
      - [PASS] Size of vaults should match
      - [PASS] THEN vault-1 comes out on top
  - PARENT_TEST__MULTI_PARENT: WHEN new note has multiple parents in different vaults
    - AND note from vault-1 had last visit
      - [PASS] Size of vaults should match
      - [PASS] THEN vault-1 comes out on top
    - AND note from vault-2 had last visit
      - [PASS] Size of vaults should match
      - [PASS] THEN vault-2 comes out on top
