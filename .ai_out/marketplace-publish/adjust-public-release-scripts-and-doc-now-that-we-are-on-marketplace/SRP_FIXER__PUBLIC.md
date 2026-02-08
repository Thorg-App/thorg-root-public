# SRP Analysis: Marketplace Publishing Scripts

## Files Analyzed

1. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/publish_externally_to_vsc_marketplace.sh`
2. `/usr/local/workplace/mirror/thorg-root-mirror-2/release_to_public.sh`

## Findings

### 1. `publish_externally_to_vsc_marketplace.sh` - SRP COMPLIANT

This script has a single, clear responsibility: **publish a pre-built VSIX to VS Code Marketplace**.

All operations within the script serve this one purpose:
- Token validation (prerequisite for publishing)
- Token export (setup for vsce CLI)
- vsce publish execution (core action)
- Version verification (post-publish validation)

These steps all change together when marketplace publishing requirements change. This is ONE cohesive unit of responsibility.

### 2. `release_to_public.sh` - MINOR SRP VIOLATION FOUND AND FIXED

#### Violation

The script called `./build_install.sh` which has TWO responsibilities:
1. Build the VSIX file
2. Install the VSIX locally into VSCode

For the public release workflow, only the BUILD is needed. The local installation is an unnecessary side effect that couples the release script to local development concerns.

#### Fix Applied

Changed line 40 from:
```bash
eai2 ./build_install.sh
```

To:
```bash
eai2 ./build.sh
```

This ensures the release script only performs the action it needs (building), without triggering unrelated behavior (local installation).

#### Overall Script SRP Assessment

After the fix, `release_to_public.sh` is SRP-compliant as a **release orchestration script**. Its single responsibility is: "orchestrate the public release workflow."

The script correctly delegates specific tasks to focused scripts:
- Version bumping: `version_bump.sh`, `npm version`
- Building: `release_light.sh`, `build.sh`
- Publishing: `publish_externally_to_vsc_marketplace.sh`
- Notes: `notes_thorg_app.full_publish_of_external_hierarchy`

All steps in the orchestration change together when the release process changes - this is ONE axis of change.

## Summary

| File | SRP Status | Action |
|------|------------|--------|
| `publish_externally_to_vsc_marketplace.sh` | COMPLIANT | None needed |
| `release_to_public.sh` | MINOR VIOLATION | Fixed: `build_install.sh` -> `build.sh` |

## Change Made

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/release_to_public.sh`

**Line 40:** Changed `./build_install.sh` to `./build.sh`

**Rationale:** The release script should only build the VSIX, not install it locally. `build.sh` has the single responsibility of building; `build_install.sh` mixes building with local installation.
