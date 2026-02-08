#!/usr/bin/env bash

# Runs all Thorg tests on Linux prior to release.
#
# This is a root-level convenience script that delegates to the main implementation at:
# source/tools/linux-build-scripts/build_and_run_thorg_tests_on_linux_prior_to_release.sh
#
# The orchestration script runs comprehensive testing for Linux pre-release validation:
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
# Example:
#   ./build_and_run_thorg_tests_on_linux_prior_to_release.sh

set -euo pipefail


# Quick platform check for helpful error message
if [[ "$(uname -s)" != "Linux" ]]; then
    echo "ERROR: This script must be run on Linux." >&2
    echo "Detected OS: [$(uname -s)]" >&2
    exit 1
fi


# Quick clean up at start of script.
rm -rf /tmp/asgard_test/

# Derive THORG_ROOT from script location
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Verify we're in a valid thorg root directory
MARKER_FILE="${SCRIPT_DIR}/thorg_root_marker"
if [[ ! -f "${MARKER_FILE}" ]]; then
    echo "ERROR: Not a valid thorg root directory." >&2
    echo "Expected marker file not found: [${MARKER_FILE}]" >&2
    echo "Please run this script from the thorg repository root." >&2
    exit 1
fi

# Delegate to the main implementation
MAIN_SCRIPT="${SCRIPT_DIR}/source/tools/linux-build-scripts/build_and_run_thorg_tests_on_linux_prior_to_release.sh"

if [[ ! -f "${MAIN_SCRIPT}" ]]; then
    echo "ERROR: Main script not found: [${MAIN_SCRIPT}]" >&2
    exit 1
fi

exec "${MAIN_SCRIPT}" --thorg-root "${SCRIPT_DIR}"
