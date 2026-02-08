#!/usr/bin/env bash

# Runs Kotlin-MP tests for Linux pre-release validation.
#
# Executes clean build with unit, integration, and load tests for Kotlin-MP.
# Excludes percentile and endurance tests (too time-consuming for pre-release).
#
# This script provides orchestration (step numbering, timing) while the
# component script (clean_build_test_for_linux_release.sh) does the actual work.

set -euo pipefail

# Get script directory and load shared utilities
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "${SCRIPT_DIR}/_shared_utilities.sh"

# Get THORG_ROOT (expect it to be set by caller, or derive from script path)
if [[ -z "${THORG_ROOT:-}" ]]; then
    THORG_ROOT="$(get_thorg_root_from_script_path "${BASH_SOURCE[0]}")"
    export THORG_ROOT
fi

write_section_header "STEP 1: Kotlin-MP"
echo "Running: clean build with unit, integ, load tests"
echo "(excluding percentile and endurance tests)"

KOTLIN_MP_DIR="${THORG_ROOT}/source/libraries/kotlin-mp"
KOTLIN_MP_SCRIPT="${KOTLIN_MP_DIR}/clean_build_test_for_linux_release.sh"

invoke_build_step "Kotlin-MP" "${KOTLIN_MP_SCRIPT}" "${KOTLIN_MP_DIR}"

if [[ "${BUILD_STEP_RESULT}" != "PASSED" ]]; then
    echo ""
    write_banner "KOTLIN-MP FAILED" "red"
    echo "Please fix the Kotlin-MP failures before continuing."
    exit 1
fi

duration_formatted="$(format_duration_seconds_to_hhmmss "${BUILD_STEP_DURATION_SECONDS}")"
echo -e "\033[32mKotlin-MP tests completed successfully.\033[0m"
echo "Duration: ${duration_formatted}"
exit 0
