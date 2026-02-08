# Code Review: migrate-ei-to-ei2-usage

**Branch:** migrate-ei-to-ei2-usage
**Base:** master (8ab3ce2498f512a7818a4a2674006c5f9c2c1329)
**Reviewer:** Claude Opus 4.5
**Date:** 2026-02-04

## Verdict: READY

## Summary

This PR migrates shell script usages from `ei` to `ei2` across the thorg-root project. The migration is a straightforward find-and-replace operation that changes the command execution wrapper function used in various shell scripts.

### What Changed

16 shell scripts were modified, replacing `ei` with `ei2`:

- `/format_code.sh` (2 occurrences)
- `/shell/env/modules/asgard.sh` (4 occurrences)
- `/shell/env/modules/init.sh` (2 occurrences)
- `/shell/env/modules/thorg_dev.jenkins.sh` (2 occurrences)
- `/shell/env/modules/thorg_dev.server.sh` (4 occurrences)
- `/shell/env/modules/thorg_dev.sh` (1 occurrence)
- `/shell/env/modules/thorg_dev.test_data.sh` (5 occurrences)
- `/source/libraries/kotlin-mp/build_integ_only_no_load_tests.sh` (2 occurrences)
- `/source/libraries/kotlin-mp/build_unit_test_only_no_integ_tests.sh` (1 occurrence)
- `/source/poc/thorg_url/impl/install/reinstall_apple_script_as_app.sh` (1 occurrence)
- `/source/tools/jenkins/pipeline/impl/percentile/percentile_tests_without_multiply_factor.sh` (1 occurrence)
- `/source/tools/jenkins/pipeline/jenkins_execute_percentile_tests.sh` (3 occurrences)
- `/source/tools/jenkins/pipeline/jenkins_hi_world.sh` (2 occurrences)
- `/submodule.thorg-vault-private.sync_with_latest.sh` (5 occurrences)

### Behavioral Comparison

Both `ei` and `ei2` are command execution wrappers that:
1. Execute the provided command
2. Throw/fail on error

The key difference is that `ei2` adds execution time logging via `_execute__log_execution_time_to_tsv`, providing better observability for debugging and performance analysis.

```bash
# ei (old)
ei () {
    execute_or_interrupt "${@:?}"
}

# ei2 (new) - adds timing
ei2 () {
    local cmd="${1:?cmd}"
    shift
    # ... timing logic ...
    "${cmd:?}" "${@}" || throw "Failed to run [${cmd:?}${args_quoted}] in PWD=[$PWD]"
    # ... log execution time ...
}
```

## CRITICAL Issues

None.

## IMPORTANT Issues

None.

## Suggestions

None.

## Verification

- [x] Sanity check passed (`./sanity_check.sh`)
- [x] All `ei` usages in project scope migrated (remaining `ei` usages are in `submodules/gitlab-glassthought-bash-env/` which is external)
- [x] Error handling behavior preserved (both throw on failure)

## Documentation Updates Needed

None. This is a mechanical migration with no behavioral changes affecting documentation.

## Recommendation

**Approve and merge.** This is a clean, mechanical migration that adds execution time logging without changing error handling behavior. The sanity check confirms the shell scripts function correctly after the migration.
