---
spec: "com.thorg.core.orchestration.impl.thorg_kernel_impl.ThorgKernelImplToAtLeastHierarchyIsReadyScenario2IntegTest"
status: PASSED
total: 32
passed: 32
failed: 0
skipped: 0
---

- initialization
  - GIVEN workspace VAULT1_A1_A2_A3__VAULT2_A1_A2_A3 initialized to at least HierarchyIsReady
    - a1_vault1
      - [PASS] a1_vault1 should have a2 as child
      - [PASS] a1_vault1 should have expected title
      - [PASS] a1_vault1 should not have parents
      - [PASS] should have 2 children
      - [PASS] should not be stub
    - a1_vault2
      - [PASS] a1_vault2 should have 2 children
      - [PASS] a1_vault2 should have a2 as child
      - [PASS] a1_vault2 should have expected title
      - [PASS] a1_vault2 should not have parents
      - [PASS] should not be stub
    - a2_vault1
      - [PASS] should contain parents a1_vault1 and a1_vault2
      - [PASS] should have 2 children
      - [PASS] should have 2 parents
      - [PASS] should have a3 children
      - [PASS] should have expected title
      - [PASS] should not be stub
    - a2_vault2
      - [PASS] should contain parents a1_vault1 and a1_vault2
      - [PASS] should have 2 children
      - [PASS] should have 2 parents
      - [PASS] should have a3 children
      - [PASS] should have expected title
      - [PASS] should not be stub
    - a3_vault1
      - [PASS] should contain parents a2_vault1 and a2_vault2
      - [PASS] should have 2 parents
      - [PASS] should have expected title
      - [PASS] should not be stub
      - [PASS] should not have children
    - a3_vault2
      - [PASS] should contain parents a2_vault1 and a2_vault2
      - [PASS] should have 2 parents
      - [PASS] should have expected title
      - [PASS] should not be stub
      - [PASS] should not have children
