---
spec: "com.thorg.core.kernel.kernelLifeCycle.close.ThorgKernelCloseIntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- ThorgKernelCloseIntegTest
  - WHEN we close the kernel
    - [PASS] THEN count of active non-daemon threads should not increase
    - [PASS] THEN we are able to Restart the kernel
