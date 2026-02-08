---
spec: "com.thorg.core.data.core.vault.impl.VaultInitializerTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- VaultInitializer
  - GIVEN neither workspace_config.json nor dendron.yml exists
    - [PASS] THEN excludes hidden directories from fallback
    - [PASS] THEN falls back to reading workspace child directories
    - [PASS] THEN persists discovered vaults to workspace_config.json
  - GIVEN only dendron.yml exists (no workspace_config.json)
    - [PASS] THEN migrates dendron.yml to workspace_config.json
    - [PASS] THEN returns vaults from newly created workspace_config.json
  - GIVEN workspace_config.json exists
    - [PASS] THEN does NOT migrate even if dendron.yml also exists
    - [PASS] THEN uses workspace_config.json directly
