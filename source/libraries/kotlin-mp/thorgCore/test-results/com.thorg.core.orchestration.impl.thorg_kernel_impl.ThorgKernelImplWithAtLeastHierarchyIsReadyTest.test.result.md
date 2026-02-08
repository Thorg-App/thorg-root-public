---
spec: "com.thorg.core.orchestration.impl.thorg_kernel_impl.ThorgKernelImplWithAtLeastHierarchyIsReadyTest"
status: PASSED
total: 11
passed: 11
failed: 0
skipped: 0
---

- ThorgKernelImplTest
  - GIVEN workspace VAULT1_A1_A3__VAULT2_A1_A3 initialized to at least HierarchyIsReady
    - [PASS] a1 should have expected title
    - [PASS] a1 should not have parents
    - [PASS] a3 should not have children
    - check created stub from a3 perspective
      - [PASS] a3 from vault1 should contain stub as only parent
      - [PASS] a3 from vault2 should contain stub as only parent
      - [PASS] stub has a3 children
    - check stub by itself
      - [PASS] Check that stub has expected title
      - [PASS] Check that that stub is marked as stub
    - check the created stub from a1 perspective
      - [PASS] Check that stub has expected parents
      - [PASS] a1 from vault1 and a2 from vault2 should parent the same instance stub note
    - [PASS] workspace should have expected status
