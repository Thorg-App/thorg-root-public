# DRY Analysis: Marketplace Publishing Scripts

## Files Analyzed

1. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/publish_externally_to_vsc_marketplace.sh`
2. `/usr/local/workplace/mirror/thorg-root-mirror-2/release_to_public.sh`

## Potential DRY Violation Identified

### Token Validation Pattern

The token validation appears in both files:

**release_to_public.sh (lines 18-20):**
```bash
if [[ -z "${VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN:-}" ]]; then
  throw "VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN environment variable is required for marketplace publishing"
fi
```

**publish_externally_to_vsc_marketplace.sh (lines 14-16):**
```bash
if [[ -z "${VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN:-}" ]]; then
  throw "VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN environment variable is required"
fi
```

## Analysis: Is This Knowledge Duplication?

### Key Questions Applied

1. **Will this code change together or separately?**
   - If token name changes: Both change together
   - If authentication mechanism changes: Both change together

2. **Do they represent the same or different knowledge?**

### Verdict: NOT Knowledge Duplication

Despite the code similarity, these represent **different knowledge**:

| Location | Knowledge Represented | Purpose |
|----------|----------------------|---------|
| `release_to_public.sh` | "Fail-fast before expensive operations" | UX optimization: Prevents user from waiting through version bumps and builds only to fail at publish |
| `publish_externally_to_vsc_marketplace.sh` | "Script self-protection" | Safety: Ensures standalone invocation is safe |

### Why This Is Acceptable

1. **Different Contexts, Different Responsibilities**
   - `release_to_public.sh` is an orchestrator that performs many steps. Its validation is about providing good UX by failing early.
   - `publish_externally_to_vsc_marketplace.sh` is a standalone script. Its validation is about script robustness when called directly.

2. **Could Evolve Independently**
   - `release_to_public.sh` might add additional pre-flight checks (e.g., disk space, network connectivity)
   - `publish_externally_to_vsc_marketplace.sh` might add different validation (e.g., VSIX file signature verification)

3. **Extracting Would Add Complexity Without Benefit**
   - Creating a shared `validate_marketplace_token()` function would:
     - Add indirection for a 3-line check
     - Create coupling between scripts that may not need to stay coupled
     - Not provide meaningful abstraction (the validation IS the single source of truth for "is token set")

4. **Intentional Design Decision**
   - Per PLANNER review, this was explicitly accepted as appropriate redundancy

## Other DRY Considerations

No other knowledge duplication found in the analyzed files. The scripts are appropriately scoped with clear responsibilities.

## Result

**NO_CHANGES_NEEDED**

The implementation is DRY-compliant. The token validation in both files serves different purposes (fail-fast UX vs script protection) and represents different knowledge despite similar code.
