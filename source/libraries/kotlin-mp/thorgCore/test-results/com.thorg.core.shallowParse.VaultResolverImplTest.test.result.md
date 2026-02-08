---
spec: "com.thorg.core.shallowParse.VaultResolverImplTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- VaultResolverImpl
  - when resolving a file inside a single vault
    - [PASS] should return the correct vault
  - when resolving a file inside another vault
    - [PASS] should return the correct vault
  - when resolving a file that is not in any vault
    - [PASS] should throw an VaultNotFoundException
  - when resolving a file that is not in any vault by matches the vault prefix
    - [PASS] should throw an VaultNotFoundException
  - when resolving a vault directory itself
    - [PASS] should return the vault
- when resolving a file that matches multiple vaults
  - [PASS] should throw an AsgardIllegalStateException
