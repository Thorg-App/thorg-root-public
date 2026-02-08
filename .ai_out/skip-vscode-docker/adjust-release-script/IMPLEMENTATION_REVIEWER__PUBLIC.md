# Implementation Review: Make Pre-Release Test Script Docker-Aware

## Summary

Two commits reviewed across the `adjust-release-script` branch:

**Commit 1** (`506596d47`): Adds a wrapper script `run_vscode_visual_tests_if_not_docker.sh` to skip VSCode visual tests in Docker, and wires it into `package.json`. Clean, simple, correct.

**Commit 2** (`7fc969b2c`): Replaces the monolithic `git.verify.clean_on_default_and_synced_with_origin` call in the pre-release script with inline logic that is Docker-aware (skips remote interactions) and allows branch override via `cli.ask_yes_or_no`.

**Overall Assessment**: APPROVED with one IMPORTANT issue (dead code from misuse of `eai2`/`ei2` in conditionals).

---

## CRITICAL Issues

None.

---

## IMPORTANT Issues

### 1. `ei2` and `eai2` wrappers make if-body error messages unreachable (dead code)

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/tools/linux-build-scripts/build_and_run_thorg_tests_on_linux_prior_to_release.sh`

**Lines affected**: 99-103 (step 1) and 131-136 (step 4)

**Issue**: Both `ei2` and `eai2` call `throw` on command failure (see `ei2.sh:18` and `eai2.sh:30`). `throw` calls `interrupt` which calls `interrupt_quietly` which either `exit`s or sends `kill -INT 0` to the process group. This means control **never returns** to the caller on failure -- the process terminates inside the wrapper.

As a result, the custom error messages in the `if` bodies are unreachable dead code:

```bash
# Step 1 (line 99): ei2 will throw on failure, never reaching lines 100-103
if ! ei2 git.is_clean; then
    echo ""
    write_banner "GIT VERIFICATION FAILED" "red"        # UNREACHABLE
    echo "Working directory is not clean ..."            # UNREACHABLE
    exit 1                                               # UNREACHABLE
fi

# Step 4 (line 131): eai2 will throw on failure, never reaching lines 132-135
if ! eai2 git.are.same_commit "${default_branch}" "origin/${default_branch}"; then
    echo ""
    write_banner "GIT VERIFICATION FAILED" "red"        # UNREACHABLE
    echo "Local [${default_branch}] is not in sync..." # UNREACHABLE
    exit 1                                               # UNREACHABLE
fi
```

**Impact**: When `git.is_clean` fails, the user sees `eai2`'s generic "Failed to run [git.is_clean]" error instead of the intended "Working directory is not clean" message. Same for the sync check. The script still terminates correctly (no functional bug), but the user experience is degraded and the code is misleading about its own error handling.

**Note**: Step 3 (line 115) correctly uses bare `are_equal` without a wrapper, so its error handling works as intended.

**Fix**: Call the underlying functions directly in the `if` condition, without the `ei2`/`eai2` wrappers:

```bash
# Step 1: Call git.is_clean directly
if ! git.is_clean; then
    echo ""
    write_banner "GIT VERIFICATION FAILED" "red"
    echo "Working directory is not clean (uncommitted changes detected)."
    exit 1
fi

# Step 4: Call git.are.same_commit directly
if ! git.are.same_commit "${default_branch}" "origin/${default_branch}"; then
    echo ""
    write_banner "GIT VERIFICATION FAILED" "red"
    echo "Local [${default_branch}] is not in sync with [origin/${default_branch}]."
    exit 1
fi
```

This preserves the custom error messages while still failing the script on error. The `set -euo pipefail` and explicit `exit 1` ensure the script terminates.

---

## Suggestions

### 1. Consider whether `cli.ask_yes_or_no` can hang in non-interactive Docker

**Lines**: 121

The branch override prompt (`cli.ask_yes_or_no`) runs unconditionally on both Docker and non-Docker paths. `cli.ask_yes_or_no` uses `read -p` which reads from stdin. If the Docker container is launched non-interactively (no `-it` flags), `read` may hang indefinitely or read EOF and loop forever (the `while true` loop in `cli.ask_yes_no` only breaks on `y`/`n`).

In practice, this is likely fine because:
- In Docker, the script is probably run interactively (the implementor confirmed testing it interactively in Docker).
- If stdin is closed/EOF, `read` will return non-zero and bash would handle it via `set -e`.

However, if there is a scenario where this script runs non-interactively in Docker on a non-default branch, it would hang. Consider whether Docker environments should auto-accept the override:

```bash
if is_in_docker; then
    echo "Proceeding on branch [${current_branch}] (Docker: auto-accepted)."
elif ! cli.ask_yes_or_no "Continue anyway on branch [${current_branch}]?"; then
    write_banner "GIT VERIFICATION FAILED" "red"
    echo "User chose not to continue on non-default branch."
    exit 1
fi
```

This is a low-priority suggestion -- only relevant if the script may run non-interactively.

### 2. Step 4 sync check uses `default_branch` even when user overrode to a different branch

**Lines**: 131

When the user is on branch `feature-x` and accepts the override, step 4 still checks `master` vs `origin/master`. This is consistent with the original function's behavior (which always checked the default branch), but the semantics are worth documenting. If the intent is "ensure the repo is in a good state", checking the default branch sync is reasonable even when running from another branch.

No action needed -- just noting for clarity.

---

## Commit 1 Review (VSCode visual tests Docker skip)

The first commit (`506596d47`) was already reviewed in the prior review cycle. The implementation is clean:

- `run_vscode_visual_tests_if_not_docker.sh`: Correct Docker detection, proper `set -euo pipefail`, exit 0 on skip, self-contained (no bash-env dependency needed from npm context).
- `package.json`: Correctly wires the wrapper script in place of the direct npm commands.
- Both files are now committed (the prior review's IMPORTANT issue about untracked file has been resolved).

No new issues found.

---

## Review Criteria Assessment

| Criterion | Assessment |
|-----------|------------|
| Correctness | PASS with caveat -- `ei2`/`eai2` wrappers make custom error messages unreachable (script still terminates correctly) |
| Robustness | PASS -- Docker detection, clean checks, and branch override all work |
| Maintainability | PASS -- Clear numbered steps with comments, readable flow |
| KISS | PASS -- Simple inline logic, no over-engineering |
| No regressions | PASS -- Non-Docker behavior equivalent to original (both throw on failure) |
| Submodule untouched | PASS -- `git.verify.clean_on_default_and_synced_with_origin` not modified |

---

## Conclusion

The implementation correctly achieves all three requirements: Docker-aware git verification, branch override via `cli.ask_yes_or_no`, and no submodule modifications. The one IMPORTANT issue is that `ei2`/`eai2` wrappers should be removed from steps 1 and 4 so the custom error messages are actually reachable. This is a straightforward fix (remove the wrappers, call functions directly).
