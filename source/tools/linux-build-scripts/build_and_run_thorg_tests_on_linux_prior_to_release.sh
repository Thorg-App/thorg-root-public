#!/usr/bin/env bash

# Runs all Thorg tests on Linux prior to release.
#
# This orchestration script runs comprehensive testing for Linux pre-release validation:
#
# 1. Git Verification: Ensures clean state on default branch, synced with origin
#
# 2. Kotlin-MP: Unit, integration, and load tests
#    - Excludes: percentile load tests and endurance tests (too time-consuming)
#
# 3. VSCode Extension: All tests (unit, integration, load)
#
# IMPORTANT: This script must be run on Linux with the shell environment sourced.
#
# Arguments:
#   --thorg-root <path>  Optional. The THORG_ROOT directory. If not provided, derives from script location.
#
# Example:
#   ./build_and_run_thorg_tests_on_linux_prior_to_release.sh
#   ./build_and_run_thorg_tests_on_linux_prior_to_release.sh --thorg-root /path/to/thorg

set -euo pipefail

# Get script directory and load shared utilities
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
IMPL_DIR="${SCRIPT_DIR}/impl"
source "${IMPL_DIR}/_shared_utilities.sh"

# ============================================================
# Parse Arguments
# ============================================================

THORG_ROOT_ARG=""

while [[ $# -gt 0 ]]; do
    case "$1" in
        --thorg-root)
            THORG_ROOT_ARG="$2"
            shift 2
            ;;
        *)
            echo "Unknown argument: $1" >&2
            exit 1
            ;;
    esac
done

# ============================================================
# Initialization
# ============================================================

# Validate Linux platform
assert_linux_platform

# Set THORG_ROOT
if [[ -n "${THORG_ROOT_ARG}" ]]; then
    THORG_ROOT="${THORG_ROOT_ARG}"
else
    THORG_ROOT="$(get_thorg_root_from_script_path "${BASH_SOURCE[0]}")"
fi
export THORG_ROOT

write_banner "THORG LINUX PRE-RELEASE TEST SUITE"

echo "THORG_ROOT: [${THORG_ROOT}]"
echo ""
echo "This script will run:"
echo "  1. Git verification (clean state, default branch, synced)"
echo "  2. Kotlin-MP: clean build with unit, integ, load tests"
echo "     (excluding percentile and endurance tests)"
echo "  3. VSCode Extension: clean build with all tests"
echo ""

# Track overall timing
overall_start_time=$(date +%s)

# Track results
kotlin_mp_result="NOT_RUN"
kotlin_mp_duration_seconds=0
vscode_result="NOT_RUN"
vscode_duration_seconds=0

# ============================================================
# STEP 0: Git Verification
# ============================================================
write_section_header "Git Verification"

if is_in_docker; then
    echo "Running in Docker - skipping remote git interactions."
    echo "Verifying git state: clean, on expected branch..."
else
    echo "Verifying git state: clean, on default branch, synced with origin..."
fi

cdi "${THORG_ROOT}"

# 1. Working directory must be clean (always required)
if ! git.is_clean; then
    echo ""
    write_banner "GIT VERIFICATION FAILED" "red"
    echo "Working directory is not clean (uncommitted changes detected)."
    exit 1
fi

# 2. Fetch from remote (skip in Docker - no network access)
if ! is_in_docker; then
    ei2 git fetch origin
fi

# 3. Must be on default branch (with override option)
default_branch="$(ei2 git.default_branch)"
current_branch="$(ei2 git.current_branch)"

if ! are_equal "${current_branch}" "${default_branch}"; then
    echo ""
    echo "WARNING: Not on default branch."
    echo "  Current branch:  [${current_branch}]"
    echo "  Expected branch: [${default_branch}]"
    echo ""
    if is_in_docker; then
        echo "WARNING: Running in Docker on non-default branch [${current_branch}]. Auto-accepting override."
    elif ! cli.ask_yes_or_no "Continue anyway on branch [${current_branch}]?"; then
        write_banner "GIT VERIFICATION FAILED" "red"
        echo "User chose not to continue on non-default branch."
        exit 1
    fi
    echo "Proceeding on branch [${current_branch}]."
fi

# 4. Local must match remote (skip in Docker - no network access)
if ! is_in_docker; then
    if ! git.are.same_commit "${default_branch}" "origin/${default_branch}"; then
        echo ""
        write_banner "GIT VERIFICATION FAILED" "red"
        echo "Local [${default_branch}] is not in sync with [origin/${default_branch}]."
        exit 1
    fi
fi

echo -e "\033[32mGit verification passed.\033[0m"

# ============================================================
# STEP 1: Kotlin-MP
# ============================================================
kotlin_mp_start=$(date +%s)
kotlin_mp_script="${IMPL_DIR}/run_kotlin_mp_tests.sh"

if "${kotlin_mp_script}"; then
    kotlin_mp_result="PASSED"
else
    kotlin_mp_result="FAILED"
fi

kotlin_mp_end=$(date +%s)
kotlin_mp_duration_seconds=$((kotlin_mp_end - kotlin_mp_start))

if [[ "${kotlin_mp_result}" != "PASSED" ]]; then
    # Calculate overall duration for summary
    overall_end_time=$(date +%s)
    overall_duration_seconds=$((overall_end_time - overall_start_time))

    kotlin_mp_duration_formatted=$(format_duration_seconds_to_hhmmss "${kotlin_mp_duration_seconds}")
    vscode_duration_formatted=$(format_duration_seconds_to_hhmmss "${vscode_duration_seconds}")
    overall_duration_formatted=$(format_duration_seconds_to_hhmmss "${overall_duration_seconds}")

    "${IMPL_DIR}/write_test_summary.sh" \
        --kotlin-mp-result "${kotlin_mp_result}" \
        --kotlin-mp-duration "${kotlin_mp_duration_formatted}" \
        --vscode-result "${vscode_result}" \
        --vscode-duration "${vscode_duration_formatted}" \
        --overall-duration "${overall_duration_formatted}"
    exit 1
fi

# ============================================================
# STEP 2: VSCode Extension
# ============================================================
vscode_start=$(date +%s)
vscode_script="${IMPL_DIR}/run_vscode_extension_tests.sh"

if "${vscode_script}"; then
    vscode_result="PASSED"
else
    vscode_result="FAILED"
fi

vscode_end=$(date +%s)
vscode_duration_seconds=$((vscode_end - vscode_start))

# ============================================================
# Calculate overall duration
# ============================================================
overall_end_time=$(date +%s)
overall_duration_seconds=$((overall_end_time - overall_start_time))

kotlin_mp_duration_formatted=$(format_duration_seconds_to_hhmmss "${kotlin_mp_duration_seconds}")
vscode_duration_formatted=$(format_duration_seconds_to_hhmmss "${vscode_duration_seconds}")
overall_duration_formatted=$(format_duration_seconds_to_hhmmss "${overall_duration_seconds}")

# ============================================================
# STEP 3: Commit Release Build Log (only if all tests passed)
# ============================================================
all_tests_passed="false"
if [[ "${kotlin_mp_result}" == "PASSED" && "${vscode_result}" == "PASSED" ]]; then
    all_tests_passed="true"
fi

if [[ "${all_tests_passed}" == "true" ]]; then
    commit_log_script="${IMPL_DIR}/commit_release_build_log.sh"
    "${commit_log_script}" \
        --kotlin-mp-result "${kotlin_mp_result}" \
        --kotlin-mp-duration "${kotlin_mp_duration_formatted}" \
        --vscode-result "${vscode_result}" \
        --vscode-duration "${vscode_duration_formatted}" \
        --overall-duration "${overall_duration_formatted}" || {
        # Note: We intentionally don't exit on failure here.
        # If the commit stage fails, it's logged but doesn't affect the release
        # since all tests already passed.
        echo ""
        echo "WARNING: Release commit stage failed." >&2
        echo "This does not affect the release status - all tests passed." >&2
        echo "Manual intervention may be required to update the build log." >&2
    }
fi

# ============================================================
# SUMMARY
# ============================================================
"${IMPL_DIR}/write_test_summary.sh" \
    --kotlin-mp-result "${kotlin_mp_result}" \
    --kotlin-mp-duration "${kotlin_mp_duration_formatted}" \
    --vscode-result "${vscode_result}" \
    --vscode-duration "${vscode_duration_formatted}" \
    --overall-duration "${overall_duration_formatted}"

# Explicitly propagate exit code from write_test_summary.sh
exit $?
