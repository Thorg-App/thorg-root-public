# IMPLEMENTOR_WITH_SELF_PLAN__PRIVATE.md

## Previous Task (COMPLETED)

Convert `copy_thorg_server_to_vsc.sh` logic into a gradle task - DONE

---

## Current Task Understanding

Convert the core logic of `build_install.sh` (building and installing the VSCode extension) into a Gradle task `buildAndInstall`, then update the shell scripts to use this new task.

## Done Criteria

1. New gradle task `buildAndInstall` exists in `build.gradle.kts`
2. The task depends on `vscePackage`, finds latest .vsix, installs with `code --install-extension`
3. `build_install.sh` becomes a thin wrapper calling `./gradlew buildAndInstall` + interactive parts
4. `dev_rev_patch_build_install_commit.sh` uses the new task via `build_install.sh`
5. Both scripts work correctly

## Codebase Recon

- `vscePackage` task already:
  - Depends on `prepareBuild` (copies artifacts, installs deps, builds)
  - Removes old .vsix files via `removeVsixFiles`
  - Packages via vsce
  - Verifies via `verifyVsixBuilt`
- Pattern for Exec tasks: use `commandLine()` with proper platform handling
- `build.sh` calls `npm run gradle:vscePackage` which runs `./gradlew vscePackage`

## Plan

**Goal**: Create gradle task `buildAndInstall` and simplify shell scripts.

**Steps**:
1. [x] Read existing files to understand patterns
2. [x] Add `buildAndInstall` task to `build.gradle.kts`
3. [x] Update `build_install.sh` to call `./gradlew buildAndInstall` + interactive parts
4. [x] Verify `dev_rev_patch_build_install_commit.sh` works (already calls `./build_install.sh`)
5. [x] Test `./gradlew buildAndInstall --dry-run` - PASSED (correct dependency chain)

**Files modified**:
- `build.gradle.kts` - Added `buildAndInstall` task
- `build_install.sh` - Simplified to thin wrapper

## Status: COMPLETED

The gradle task `buildAndInstall`:
- Depends on `vscePackage` which handles all the build steps
- Finds the single .vsix file in project directory
- Validates exactly one .vsix exists (fails if 0 or multiple)
- Runs `code --install-extension` to install it
- Uses ProcessBuilder for configuration cache compatibility
- Prints success message

The `build_install.sh` script:
- Calls `./gradlew buildAndInstall`
- Adds interactive parts: sleep 2 seconds, open VSCode with `code --reuse-window`
- Keeps the user experience with prompts to reload VSCode
