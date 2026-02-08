---
spec: "com.thorg.core.data.core.vault.registration.VaultRegistrationValidatorTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- VaultRegistrationValidator.validate
  - GIVEN directory with root.md containing valid id
    - [PASS] THEN returns ValidRootMd
  - GIVEN directory with root.md having blank id
    - [PASS] THEN returns MalformedRootMd with missingField=id
  - GIVEN directory with root.md having malformed frontmatter
    - [PASS] THEN returns MalformedRootMd with missingField=frontmatter
  - GIVEN directory with root.md having whitespace-only id
    - [PASS] THEN returns MalformedRootMd with missingField=id
  - GIVEN directory with root.md missing id field
    - [PASS] THEN returns MalformedRootMd with missingField=id
  - GIVEN directory without root.md
    - [PASS] THEN returns NoRootMd
