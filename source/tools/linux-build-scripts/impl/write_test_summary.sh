#!/usr/bin/env bash

# Writes the test results summary for Linux pre-release testing.
#
# Displays a formatted summary of all test results including:
# - Kotlin-MP test results
# - VSCode Extension test results
# - Total duration
# - Final verdict (pass/fail)
#
# Arguments:
#   --kotlin-mp-result <PASSED|FAILED>
#   --kotlin-mp-duration <HH:MM:SS>
#   --vscode-result <PASSED|FAILED>
#   --vscode-duration <HH:MM:SS>
#   --overall-duration <HH:MM:SS>
#
# Exit code: 0 if all passed, 1 if any failed.

set -euo pipefail

# Get script directory and load shared utilities
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "${SCRIPT_DIR}/_shared_utilities.sh"

# ============================================================
# Parse Arguments
# ============================================================

KOTLIN_MP_RESULT=""
KOTLIN_MP_DURATION=""
VSCODE_RESULT=""
VSCODE_DURATION=""
OVERALL_DURATION=""

while [[ $# -gt 0 ]]; do
    case "$1" in
        --kotlin-mp-result)
            KOTLIN_MP_RESULT="$2"
            shift 2
            ;;
        --kotlin-mp-duration)
            KOTLIN_MP_DURATION="$2"
            shift 2
            ;;
        --vscode-result)
            VSCODE_RESULT="$2"
            shift 2
            ;;
        --vscode-duration)
            VSCODE_DURATION="$2"
            shift 2
            ;;
        --overall-duration)
            OVERALL_DURATION="$2"
            shift 2
            ;;
        *)
            echo "Unknown argument: $1" >&2
            exit 1
            ;;
    esac
done

# Validate required arguments
if [[ -z "${KOTLIN_MP_RESULT}" || -z "${KOTLIN_MP_DURATION}" ||
      -z "${VSCODE_RESULT}" || -z "${VSCODE_DURATION}" ||
      -z "${OVERALL_DURATION}" ]]; then
    echo "ERROR: Missing required arguments." >&2
    echo "Required: --kotlin-mp-result, --kotlin-mp-duration, --vscode-result, --vscode-duration, --overall-duration" >&2
    exit 1
fi

# ============================================================
# SUMMARY
# ============================================================
write_banner "TEST RESULTS SUMMARY"

echo "Component               Result      Duration"
echo "----------------------  ----------  ----------"

write_result_line "Kotlin-MP" "${KOTLIN_MP_RESULT}" "${KOTLIN_MP_DURATION}"
write_result_line "VSCode Extension" "${VSCODE_RESULT}" "${VSCODE_DURATION}"

echo "----------------------  ----------  ----------"
printf "Total                               %s\n" "${OVERALL_DURATION}"
echo ""

# Final verdict
all_passed="false"
if [[ "${KOTLIN_MP_RESULT}" == "PASSED" && "${VSCODE_RESULT}" == "PASSED" ]]; then
    all_passed="true"
fi

if [[ "${all_passed}" == "true" ]]; then
    write_banner "ALL LINUX PRE-RELEASE TESTING PASSED" "green"
    echo -e "\033[32mTests completed:\033[0m"
    echo -e "\033[32m  - Kotlin-MP: unit, integ, load tests\033[0m"
    echo "    (excluding percentile and endurance)"
    echo -e "\033[32m  - VSCode: all tests (unit, integ, load)\033[0m"
    echo ""
    write_banner "SAFE TO RELEASE FROM LINUX PERSPECTIVE" "green"
    exit 0
else
    write_banner "LINUX PRE-RELEASE TESTING FAILED" "red"
    echo -e "\033[31mFailed components:\033[0m"
    if [[ "${KOTLIN_MP_RESULT}" != "PASSED" ]]; then
        echo -e "\033[31m  - Kotlin-MP\033[0m"
    fi
    if [[ "${VSCODE_RESULT}" != "PASSED" ]]; then
        echo -e "\033[31m  - VSCode Extension\033[0m"
    fi
    echo ""
    echo "Please fix the failures before releasing."
    exit 1
fi
