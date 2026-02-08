---
spec: "com.thorg.testsetup.asserter.RawIndexAsserterImplIntegTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- GIVEN a brand new kernel with 2 vaults
  - [PASS] SANITY-CHECK: vaults size
  - [PASS] THEN assertContainsNoteId throws on non existent id
  - [PASS] THEN assertDoesNotContainNoteId passes with non i-dont-exist id
  - [PASS] THEN asserter passes finding root note ids
  - [PASS] THEN asserter passes with correct size of documents
  - WHEN we add 2 notes into the index
    - [PASS] THEN asserter finds note1
    - [PASS] THEN asserter finds note2
    - [PASS] THEN the size passed with 4
