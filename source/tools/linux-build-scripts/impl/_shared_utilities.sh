#!/usr/bin/env bash

# Shared utilities for Linux build scripts.
#
# Contains common functions used across Linux build and test scripts:
# - Console output formatting (banners, result lines)
# - THORG_ROOT derivation from script path
# - Step execution with timing
#
# NOTE: This file does NOT duplicate functions already available in the shell environment:
# - echo.green, echo.dim, print.dim - colored output
# - eai2, ei2 - command execution with timing
# - throw - error termination

set -euo pipefail

# ============================================================
# Console Output Formatting
# ============================================================

# Prints a section header with dashes
# Usage: write_section_header "Title"
write_section_header() {
    local title="${1:?title required}"
    echo ""
    echo "------------------------------------------------------------"
    echo "${title}"
    echo "------------------------------------------------------------"
}

# Prints a prominent banner with equals signs
# Usage: write_banner "Title" [color]
# color: green, red, cyan (default: cyan)
write_banner() {
    local title="${1:?title required}"
    local color="${2:-cyan}"

    echo ""
    case "${color}" in
        green)
            echo -e "\033[32m============================================================\033[0m"
            echo -e "\033[32m    ${title}\033[0m"
            echo -e "\033[32m============================================================\033[0m"
            ;;
        red)
            echo -e "\033[31m============================================================\033[0m"
            echo -e "\033[31m    ${title}\033[0m"
            echo -e "\033[31m============================================================\033[0m"
            ;;
        *)
            echo -e "\033[36m============================================================\033[0m"
            echo -e "\033[36m    ${title}\033[0m"
            echo -e "\033[36m============================================================\033[0m"
            ;;
    esac
    echo ""
}

# Prints a result line in table format
# Usage: write_result_line "Component Name" "PASSED|FAILED" "HH:MM:SS"
write_result_line() {
    local component_name="${1:?component_name required}"
    local result="${2:?result required}"
    local duration="${3:?duration required}"

    local color_code
    if [[ "${result}" == "PASSED" ]]; then
        color_code="\033[32m"  # green
    else
        color_code="\033[31m"  # red
    fi
    local reset="\033[0m"

    # Format: left-align component (22 chars), result (10 chars), duration
    printf "${color_code}%-22s  %-10s  %s${reset}\n" "${component_name}" "${result}" "${duration}"
}

# ============================================================
# Time Formatting
# ============================================================

# Converts seconds to HH:MM:SS format
# Usage: format_duration_seconds_to_hhmmss <seconds>
# Returns: Formatted string via stdout
format_duration_seconds_to_hhmmss() {
    local total_seconds="${1:?seconds required}"

    local hours=$((total_seconds / 3600))
    local minutes=$(((total_seconds % 3600) / 60))
    local seconds=$((total_seconds % 60))

    printf "%02d:%02d:%02d" "${hours}" "${minutes}" "${seconds}"
}

# ============================================================
# THORG_ROOT Management
# ============================================================

# Derives THORG_ROOT from the script location by finding thorg_root_marker
# Usage: get_thorg_root_from_script_path "/path/to/script.sh"
# Returns: THORG_ROOT path via stdout, or exits with error if not found
get_thorg_root_from_script_path() {
    local script_path="${1:?script_path required}"

    # Get the directory containing the script
    local dir
    dir="$(cd "$(dirname "${script_path}")" && pwd)"

    # Walk up directory tree looking for thorg_root_marker
    while [[ -n "${dir}" && "${dir}" != "/" ]]; do
        if [[ -f "${dir}/thorg_root_marker" ]]; then
            echo "${dir}"
            return 0
        fi
        dir="$(dirname "${dir}")"
    done

    echo "ERROR: Could not find thorg root directory." >&2
    echo "No 'thorg_root_marker' file found in parent directories of [${script_path}]" >&2
    return 1
}

# ============================================================
# Platform Validation
# ============================================================

# Validates that the script is running on Linux
# Usage: assert_linux_platform
assert_linux_platform() {
    if [[ "$(uname -s)" != "Linux" ]]; then
        echo "ERROR: This script must be run on Linux." >&2
        echo "Detected OS: [$(uname -s)]" >&2
        return 1
    fi
}

# ============================================================
# Step Execution
# ============================================================

# Global variables for capturing build step results
# These are set by invoke_build_step and read by the caller
BUILD_STEP_RESULT=""
BUILD_STEP_DURATION_SECONDS=0

# Executes a build step script with timing and error handling
# Usage: invoke_build_step "Step Name" "/path/to/script.sh" [working_directory]
# Sets: BUILD_STEP_RESULT ("PASSED"|"FAILED"), BUILD_STEP_DURATION_SECONDS
invoke_build_step() {
    local step_name="${1:?step_name required}"
    local script_path="${2:?script_path required}"
    local working_directory="${3:-}"

    BUILD_STEP_RESULT="NOT_RUN"
    BUILD_STEP_DURATION_SECONDS=0

    local start_time
    start_time=$(date +%s)

    if [[ ! -f "${script_path}" ]]; then
        echo "Script not found: [${script_path}]" >&2
        BUILD_STEP_RESULT="FAILED"
        return 1
    fi

    local original_dir=""
    if [[ -n "${working_directory}" ]]; then
        original_dir="$(pwd)"
        cd "${working_directory}" || {
            echo "Failed to change to directory: [${working_directory}]" >&2
            BUILD_STEP_RESULT="FAILED"
            return 1
        }
    fi

    local exit_code=0
    "${script_path}" || exit_code=$?

    if [[ -n "${original_dir}" ]]; then
        cd "${original_dir}" || true
    fi

    local end_time
    end_time=$(date +%s)
    BUILD_STEP_DURATION_SECONDS=$((end_time - start_time))

    if [[ ${exit_code} -eq 0 ]]; then
        BUILD_STEP_RESULT="PASSED"
    else
        BUILD_STEP_RESULT="FAILED"
    fi
}
