---
spec: "com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.FileSystemCopierTest"
status: PASSED
total: 11
passed: 11
failed: 0
skipped: 0
---

- FileSystemCopierTest
  - shouldCopyNote
    - exact matches
      - [PASS] SHOULD NOT copy note 't.doc.internal' (not exact match)
      - [PASS] SHOULD copy note 't'
    - hierarchy matches - rel
      - [PASS] SHOULD NOT copy note 'release' (no dot separator)
      - [PASS] SHOULD NOT copy note 'relevant' (no dot separator)
      - [PASS] SHOULD copy note 'rel' (hierarchy root)
      - [PASS] SHOULD copy note 'rel.foo' (child)
      - [PASS] SHOULD copy note 'rel.foo.bar' (deep child)
    - hierarchy matches - t.ext
      - [PASS] SHOULD NOT copy note 't.extfoo' (no dot separator)
      - [PASS] SHOULD copy note 't.ext' (hierarchy root)
      - [PASS] SHOULD copy note 't.ext.foo' (child)
      - [PASS] SHOULD copy note 't.ext.foo.bar.baz' (deep child)
