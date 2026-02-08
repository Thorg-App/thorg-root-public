---
spec: "com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.PrepareExternalHierarchyForPublishConfigUnixyIntegTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- PrepareExternalHierarchyForPublishConfigUnixyIntegTest
  - PrepareExternalHierarchyForPublishConfigUnixyIntegTest
    - parse
      - --by-pass-validation flag
        - [PASS] SHOULD default force to false when --by-pass-validation not present
        - [PASS] SHOULD ignore other arguments and only check --by-pass-validation
        - [PASS] SHOULD parse --by-pass-validation flag when present
      - THORG_ROOT validation
        - [PASS] SHOULD throw exception when THORG_ROOT environment variable is not set
      - allowedHierarchyPrefixes
        - [PASS] SHOULD use simplified hierarchy prefixes (only t.ext, no rel/tags)
      - exemptDocNoteIds
        - [PASS] SHOULD initialize exemptDocNoteIds as empty set by default
