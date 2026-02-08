# Implementation Plan: VS Code Marketplace Publishing

## Problem Understanding

### Goal
Modify the Thorg extension release process to publish to VS Code Marketplace instead of S3, and simplify documentation to use a stable marketplace link rather than per-release S3 URLs.

### Key Constraints
- Token passed via `VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN` environment variable
- vsce CLI accepts token via `VSCE_PAT` env var or `-p/--pat` flag
- Keep existing S3 links in `previous-releases.md` as archive (users may reference old versions)
- No per-release note updates needed (marketplace URL is stable)

### Assumptions
- The marketplace extension is already published at: `https://marketplace.visualstudio.com/items?itemName=thorgapp.thorg-vscode`
- The `vsce publish` command can republish/update existing extensions
- CI/CD environment will have `VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN` set

---

## High-Level Architecture

### Before (S3 Flow)
```
release_to_public.sh
    |
    +--> bump versions
    +--> build VSIX
    +--> upload to S3
    +--> _update_notes_post_public_release.sh
              |
              +--> _update_thorg_vault.sh (update latest-release.md, previous-releases.md)
              +--> publish notes to notes.thorg.app
```

### After (Marketplace Flow)
```
release_to_public.sh
    |
    +--> bump versions
    +--> build VSIX
    +--> publish to VS Code Marketplace (via vsce publish --packagePath)
    +--> publish notes to notes.thorg.app (direct call, no wrapper script)
```

### Key Simplifications
1. **Remove S3 upload step** - replaced with `vsce publish`
2. **Remove per-release vault updates** - marketplace URL is stable
3. **Delete `_update_thorg_vault.sh`** - no longer needed
4. **Delete `_update_notes_post_public_release.sh`** - inline single command into release script
5. **Update documentation once** - point to marketplace, keep S3 archive
6. **Update S3 bucket note** - remove orphaned anchor point reference

---

## Implementation Phases

### Phase 1: Update `publish_externally_to_vsc_marketplace.sh`

**Goal:** Create a proper publish script that uses the token from environment variable and publishes the pre-built VSIX.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/publish_externally_to_vsc_marketplace.sh`

**Key Steps:**
1. Add shebang and strict mode
2. Accept `vsix_file` as parameter
3. Validate `VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN` environment variable is set
4. Export token as `VSCE_PAT` (what vsce expects)
5. Use `--packagePath` to publish the exact pre-built VSIX (not rebuild)
6. Add vsce publish flags matching the package args: `--allow-missing-repository`, `--allow-star-activation`, `--no-dependencies`
7. Add version verification after publish

**New Content:**
```bash
#!/usr/bin/env bash
__enable_bash_strict_mode__

# Publishes the already-built VSIX to VS Code Marketplace.
# Requires VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN environment variable.
#
# Usage: publish_externally_to_vsc_marketplace.sh <vsix_file>
#
# @AnchorPoint("anchor_point.VSC_MARKETPLACE_PUBLISH.E")
main() {
  local vsix_file="${1:?vsix_file is required}"
  files.verify_exists "${vsix_file:?}"

  if [[ -z "${VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN:-}" ]]; then
    throw "VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN environment variable is required"
  fi

  # vsce expects VSCE_PAT environment variable for authentication
  export VSCE_PAT="${VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN}"

  cdi "${THORG_VSCODE_ROOT:?}"

  # Use --packagePath to publish exact pre-built VSIX (no rebuild)
  # Use same flags as vscePackageArgs in build.gradle.kts for consistency
  eai2 vsce publish --packagePath "${vsix_file:?}" --allow-missing-repository --allow-star-activation --no-dependencies

  # Verify published version matches local version
  local local_version="$(cat package.json | jq .version -r)"
  local published_version="$(vsce show thorgapp.thorg-vscode --json | jq '.versions[0].version' -r)"

  if ! are_equal "${local_version}" "${published_version}"; then
    echo.yellow "WARNING: Published version [${published_version}] does not match local version [${local_version}]. This may indicate publishing delay or failure."
  fi
}

main "${@}"
```

**Dependencies:** None

**Verification:**
- Script is executable
- Running without token fails with clear error message
- Running without vsix_file parameter fails with clear error
- With valid token and VSIX, extension publishes to marketplace
- Version verification confirms correct version published

---

### Phase 2: Modify `release_to_public.sh`

**Goal:** Replace S3 upload with marketplace publish and inline notes publishing.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/release_to_public.sh`

**Key Steps:**
1. Add `VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN` validation in `_pre_start_checks()`
2. Remove AWS profile setup and S3 upload section (lines 58-66)
3. Remove S3 anchor point (will be handled in Phase 2b)
4. Add call to marketplace publish script with vsix_file parameter
5. Replace `_update_notes_post_public_release.sh` call with direct `notes_thorg_app.full_publish_of_external_hierarchy` call
6. Update success message to reference marketplace with bracketed values

**Changes:**
- Add to `_pre_start_checks()`:
  ```bash
  if [[ -z "${VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN:-}" ]]; then
    throw "VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN environment variable is required for marketplace publishing"
  fi
  ```

- Replace S3 section (lines 57-70) with:
  ```bash
  # --------------------------------------------------------------------------------
  # VS CODE MARKETPLACE PUBLISH
  eai2 "${THORG_VSCODE_ROOT:?}/publish_externally_to_vsc_marketplace.sh" "${vsix_file:?}"

  eai2 notes_thorg_app.full_publish_of_external_hierarchy

  echo.green "Released to VS Code Marketplace: version=[${version}], url=[https://marketplace.visualstudio.com/items?itemName=thorgapp.thorg-vscode]"
  ```

**Dependencies:** Phase 1 completed

**Verification:**
- Script runs without error
- Extension appears on marketplace with new version
- Notes are published

---

### Phase 2b: Update S3 Bucket Note (Anchor Point Cleanup)

**Goal:** Remove orphaned anchor point reference from S3 bucket documentation.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.int.aws.s3.thorg-public-releases.md`

**Key Steps:**
1. Remove `ap.upload` from frontmatter (line 8)
2. Add note explaining S3 upload has been replaced by marketplace publishing
3. Update description to indicate this is historical/archived infrastructure

**New Content:**
```markdown
---
id: jyan48csmvz3ue14jg5mhlf
title: thorg-public-releases (S3 bucket)
desc: 'Historical - S3 upload replaced by VS Code Marketplace publishing'
updated: <current timestamp>
created: 1764176164486
---

> **Note:** As of 2025, Thorg releases are published to the [VS Code Marketplace](https://marketplace.visualstudio.com/items?itemName=thorgapp.thorg-vscode). This S3 bucket is retained for historical releases only. No new uploads occur here.

Used as part of [[t.ext.how-to.install-thorg]]

- [[t.int.aws.s3.thorg-public-releases.script-used-for-bucket-creation]]
```

**Dependencies:** Phase 2 completed (S3 code removed)

**Verification:**
- No orphaned anchor point references in vault
- Note clearly indicates S3 is historical

---

### Phase 3: Delete `_update_notes_post_public_release.sh`

**Goal:** Remove obsolete wrapper script now that its single call is inlined in release_to_public.sh.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/_update_notes_post_public_release.sh`

**Key Steps:**
1. Delete the file
2. Verify no other scripts reference it

**Dependencies:** Phase 2 completed (call has been inlined)

**Verification:**
```bash
grep -r "_update_notes_post_public_release.sh" --include="*.sh" ${THORG_ROOT}
# Should return empty
```

---

### Phase 4: Delete `_update_thorg_vault.sh`

**Goal:** Remove obsolete script that updated per-release notes.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/shell/scripts/release_public/_update_thorg_vault.sh`

**Key Steps:**
1. Delete the file
2. Verify no other scripts reference it

**Dependencies:** Phase 3 completed (caller removed)

**Verification:**
```bash
grep -r "_update_thorg_vault.sh" --include="*.sh" ${THORG_ROOT}
# Should return empty
```

---

### Phase 5: Update Documentation Notes (ONE-TIME, Before First Marketplace Release)

**IMPORTANT:** These documentation changes should be committed as a ONE-TIME manual commit BEFORE the first marketplace release. They are not part of the automated release process.

**Goal:** Update thorg-vault notes to reference marketplace instead of S3.

#### 5a. Update `t.ext.how-to.install-thorg.md`

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.ext.how-to.install-thorg.md`

**Changes:**
- Remove transclusion of latest-release (`![[t.ext.how-to.install-thorg.latest-release]]`)
- Remove reference to previous-releases for "issues"
- Add direct marketplace installation steps
- Keep VSIX install instructions link for advanced users

**New Content (Installation steps section):**
```markdown
### Installation steps

Install Thorg directly from the VS Code Marketplace:

1. Open VS Code
2. Go to Extensions (Ctrl+Shift+X / Cmd+Shift+X)
3. Search for "Thorg"
4. Click Install

Or install via CLI:
```bash
code --install-extension thorgapp.thorg-vscode
```

Or visit: [Thorg on VS Code Marketplace](https://marketplace.visualstudio.com/items?itemName=thorgapp.thorg-vscode)

For manual VSIX installation (advanced), see [[t.ext.how-to.install-thorg.how-to-install-VSIX-file]].

Previous S3 releases (archive): [[t.ext.how-to.install-thorg.previous-releases]]
```

#### 5b. Update `t.ext.how-to.install-thorg.latest-release.md`

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.ext.how-to.install-thorg.latest-release.md`

**Changes:**
- Replace S3 link with marketplace link
- Make it a permanent redirect/reference

**New Content:**
```markdown
---
id: xqfq3npkmljaag30s7gi70v
title: Latest Thorg Release
desc: ''
updated: <current timestamp>
created: 1764182809929
---

Thorg is now available on the VS Code Marketplace: **[Thorg on VS Code Marketplace](https://marketplace.visualstudio.com/items?itemName=thorgapp.thorg-vscode)**
```

#### 5c. Update `t.ext.how-to.install-thorg.previous-releases.md`

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.ext.how-to.install-thorg.previous-releases.md`

**Changes:**
- Add header explaining these are archived S3 releases
- Add note that current releases are on marketplace
- Keep existing S3 links as archive

**New Content:**
```markdown
---
id: hynlzedqgm8ek2b44y3cg8b
title: Previous Thorg Releases (Archive)
desc: ''
updated: <current timestamp>
created: 1764184490557
---

> **Note:** Thorg is now available on the [VS Code Marketplace](https://marketplace.visualstudio.com/items?itemName=thorgapp.thorg-vscode). The links below are archived S3 releases for reference.

- [Thorg VSIX v0.8.0](https://thorg-public-releases.s3.us-west-1.amazonaws.com/vsix/thorg-vscode-0.8.0.vsix)
- [Thorg VSIX v0.7.0](https://thorg-public-releases.s3.us-west-1.amazonaws.com/vsix/thorg-vscode-0.7.0.vsix)
- [Thorg VSIX v0.6.0](https://thorg-public-releases.s3.us-west-1.amazonaws.com/vsix/thorg-vscode-0.6.0.vsix)
- [Thorg VSIX v0.5.0](https://thorg-public-releases.s3.us-west-1.amazonaws.com/vsix/thorg-vscode-0.5.0.vsix)
- [Thorg VSIX v0.3.0](https://thorg-public-releases.s3.us-west-1.amazonaws.com/vsix/thorg-vscode-0.3.0.vsix)
- [Thorg VSIX v0.2.0](https://thorg-public-releases.s3.us-west-1.amazonaws.com/vsix/thorg-vscode-0.2.0.vsix)
- [Thorg VSIX v0.1.0](https://thorg-public-releases.s3.us-west-1.amazonaws.com/vsix/thorg-vscode-0.1.0.vsix)
```

#### 5d. Update `t.ext.how-to.install-thorg.how-to-install-VSIX-file.md`

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.ext.how-to.install-thorg.how-to-install-VSIX-file.md`

**Changes:**
- Update intro to clarify this is for manual/advanced installation
- Remove reference to downloading from parent page (now marketplace-focused)

**New Content:**
```markdown
---
id: f52js9d921s0tktii23sxbe
title: How to install VSIX file as VSCode Plugin
desc: ''
updated: <current timestamp>
created: 1764184560373
---

> **Note:** Most users should install Thorg directly from the [VS Code Marketplace](https://marketplace.visualstudio.com/items?itemName=thorgapp.thorg-vscode). These instructions are for manual VSIX installation (e.g., from [[t.ext.how-to.install-thorg.previous-releases|archived releases]]).

### Using UI
![](./assets/submodule/for_external/Screenshot-2025_11_26T13_23_13.png){max-width: 500px, display: block, margin: 0 auto, border: 5px solid black}

Then choose the VSIX file.

### Using CLI
```bash
code --install-extension $thorg-downloaded-vsix-file
```

[Reference: VSCode documentation](https://code.visualstudio.com/docs/editor/extension-marketplace#_install-from-a-vsix)
```

**Dependencies:** None

**Verification:**
- Notes render correctly in Dendron/VSCode
- Links work
- Published to notes.thorg.app correctly

**Git Workflow:** Commit these changes manually BEFORE running the first marketplace release. This is a one-time setup.

---

## Technical Considerations

### Token Security
- Token is passed via environment variable, never hardcoded
- vsce uses `VSCE_PAT` environment variable natively
- CI/CD should have token in secrets management

### Error Handling
- Fail fast if token not set (pre-check in release script)
- vsce provides clear error messages for auth failures
- Version verification warns if published version doesn't match

### Using --packagePath (Rationale)
Using `vsce publish --packagePath ${vsix_file}` instead of bare `vsce publish`:
- **No redundant rebuild:** The VSIX is already built by `./build_install.sh`
- **Publish exact artifact:** The same VSIX that was verified (line 44) is what gets published
- **Deterministic:** No risk of different build output between package and publish steps

### Rollback Strategy
- If marketplace publish fails, the VSIX file still exists locally
- Can manually retry using `vsce publish --packagePath <path-to-vsix>`
- S3 archive remains available for previous versions

### Performance
- No significant changes to build time
- Marketplace publish typically takes 30-60 seconds
- Removes S3 upload time

---

## Testing Strategy

### Script Testing
1. Run `release_to_public.sh` with valid token - verify marketplace publish succeeds
2. Run `release_to_public.sh` without token - verify clear error message
3. Verify notes publish without errors

### Integration Testing
1. After release, verify extension appears on marketplace with correct version
2. Install extension from marketplace in fresh VS Code instance
3. Verify extension activates and basic functionality works

### Documentation Testing
1. Verify all markdown links resolve correctly
2. Check notes.thorg.app after publish for correct rendering
3. Test marketplace installation flow from documentation

---

## Files Summary

### Files to Modify
| File | Phase | Change |
|------|-------|--------|
| `source/app/thorg-vscode/publish_externally_to_vsc_marketplace.sh` | 1 | Full rewrite - add token handling, --packagePath, verification |
| `release_to_public.sh` | 2 | Replace S3 with marketplace publish, inline notes call |
| `dendron_notes/thorg-vault/t.int.aws.s3.thorg-public-releases.md` | 2b | Remove ap.upload, add historical note |
| `dendron_notes/thorg-vault/t.ext.how-to.install-thorg.md` | 5a | Update installation steps |
| `dendron_notes/thorg-vault/t.ext.how-to.install-thorg.latest-release.md` | 5b | Point to marketplace |
| `dendron_notes/thorg-vault/t.ext.how-to.install-thorg.previous-releases.md` | 5c | Add archive header |
| `dendron_notes/thorg-vault/t.ext.how-to.install-thorg.how-to-install-VSIX-file.md` | 5d | Update intro |

### Files to Delete
| File | Phase | Reason |
|------|-------|--------|
| `_update_notes_post_public_release.sh` | 3 | Inlined into release_to_public.sh |
| `shell/scripts/release_public/_update_thorg_vault.sh` | 4 | No longer needed |

---

## Recommendations Evaluation

### ACCEPTED: Use `--packagePath`
**Rationale:** Using `vsce publish --packagePath ${vsix_file}` is clearly the better approach:
- Eliminates redundant rebuild
- Publishes the exact verified artifact
- Aligns with the existing verification step that confirms VSIX exists
- More deterministic release process

### ACCEPTED: Version verification
**Rationale:** Adding verification provides valuable feedback without significant complexity:
- Simple `vsce show` command to get published version
- Warn (not fail) if mismatch, since marketplace propagation may have delay
- Helps catch silent failures

### ACCEPTED: Inline `_update_notes_post_public_release.sh`
**Rationale:** After removing the vault update call, this script contains only:
```bash
notes_thorg_app.full_publish_of_external_hierarchy
```
This single line should be inlined directly into `release_to_public.sh`. Benefits:
- One fewer script file to maintain
- More readable release flow (all steps in one file)
- Follows KISS principle

---

## Open Questions / Decisions Needed

1. **S3 Cleanup:** Should old S3 bucket be retained indefinitely, or cleaned up after transition period?
   - Recommendation: Keep for 6-12 months, then evaluate

2. **Pre-release Support:** Should the release script support `--pre-release` flag for marketplace?
   - Can be added later if needed

---

## Acceptance Criteria

1. [ ] `release_to_public.sh` publishes to VS Code Marketplace successfully
2. [ ] Token is validated before any work begins
3. [ ] No S3 upload occurs during release
4. [ ] `_update_thorg_vault.sh` is deleted
5. [ ] `_update_notes_post_public_release.sh` is deleted
6. [ ] Notes publish call is inlined in release_to_public.sh
7. [ ] Documentation notes point to marketplace
8. [ ] Previous S3 releases preserved as archive
9. [ ] notes.thorg.app reflects updated documentation
10. [ ] Anchor point in `t.int.aws.s3.thorg-public-releases.md` is removed
11. [ ] Published version verification is logged

---

## READY
