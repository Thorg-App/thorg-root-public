# Skip VSCode Visual Tests in Docker

## Summary

Modified the VSCode build scripts to conditionally skip visual tests (`test:vscode:unit` and `test:vscode:integ`) when running inside Docker.

## Changes Made

### 1. New Script: `scripts/run_vscode_visual_tests_if_not_docker.sh`

Created a shell wrapper script that:
- Detects Docker environment using `[[ -f /.dockerenv ]]` (standard pattern used in codebase)
- Skips visual tests with informative message when in Docker
- Runs `npm run test:vscode:unit && npm run test:vscode:integ` when NOT in Docker

### 2. Modified: `package.json`

Changed the `test_WithoutVSC_WithoutLoad` script from:
```json
"test_WithoutVSC_WithoutLoad": "... && npm run test:vscode:unit && npm run test:vscode:integ"
```

To:
```json
"test_WithoutVSC_WithoutLoad": "... && ./scripts/run_vscode_visual_tests_if_not_docker.sh"
```

### 3. Modified: `build_and_run_thorg_tests_on_linux_prior_to_release.sh`

Replaced the monolithic `git.verify.clean_on_default_and_synced_with_origin` call with inline logic that:
- **Docker-aware**: Skips `git fetch origin` and remote sync check (`git.are.same_commit`) when `is_in_docker` returns true
- **Branch override**: Uses `cli.ask_yes_or_no` to allow continuing on a non-default branch instead of hard-failing
- **Always enforced**: `git.is_clean` check runs in all environments

## Behavior

| Environment | Git Verification |
|-------------|-----------------|
| Docker | Clean check + branch check (with override) |
| Non-Docker | Clean check + fetch + branch check (with override) + remote sync |

| Environment | Tests Run |
|-------------|-----------|
| Docker | All tests EXCEPT `test:vscode:unit` and `test:vscode:integ` |
| Non-Docker | All tests including visual tests |

## Rationale

- **KISS**: Simple inline checks with clear numbered comments
- **Correct wrapper usage**: `ei2`/`eai2` only used for non-conditional calls (fetch, branch name queries); bare function calls used in conditionals so custom error messages are reachable
- **Docker-safe prompts**: Auto-accepts branch override in Docker to avoid hanging on `read -p` in non-interactive containers
- **Does not modify submodule**: Leaves `git.verify.clean_on_default_and_synced_with_origin` untouched
- **User-friendly**: Clear messages with bracket-delimited values per project conventions

## Files Modified

- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/tools/linux-build-scripts/build_and_run_thorg_tests_on_linux_prior_to_release.sh`
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/package.json` (previous task)
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/scripts/run_vscode_visual_tests_if_not_docker.sh` (previous task, new file)

## Testing

Verified in Docker environment:
- Docker correctly detected, remote interactions skipped
- Branch override prompt displayed and accepted with "yes"
- Git verification passed successfully
- Script proceeded to Kotlin-MP step (which failed due to unrelated Gradle lock issue)

## Review Feedback Applied

1. **Removed `ei2`/`eai2` wrappers from conditional checks** (steps 1 and 4): These wrappers call `throw` on failure, which terminates the process before the custom error messages in the `if` body could execute. Now calls `git.is_clean` and `git.are.same_commit` directly, matching the pattern of step 3 which already uses bare `are_equal`.

2. **Auto-accept branch override in Docker**: In non-interactive Docker containers, `cli.ask_yes_or_no` would hang because `read -p` waits for stdin. Now Docker automatically proceeds on non-default branches with a WARNING log instead of prompting.
