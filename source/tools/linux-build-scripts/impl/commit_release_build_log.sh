#!/usr/bin/env bash

# Commits the build log and merges to origin/master after successful pre-release testing.
#
# This script runs ONLY after all tests pass. It performs the following:
#
# 1. Creates a release branch: <short_commit_hash>_linux_release
# 2. Appends build results to build_log file
# 3. Commits the build_log on the release branch
# 4. Fetches origin/master to get latest changes
# 5. Merges the release branch into origin/master
# 6. Pushes origin/master
#
# Error handling: If git operations fail, errors are logged but do not fail
# the overall build (since all tests already passed).
#
# Arguments:
#   --kotlin-mp-result <PASSED|FAILED>
#   --kotlin-mp-duration <HH:MM:SS>
#   --vscode-result <PASSED|FAILED>
#   --vscode-duration <HH:MM:SS>
#   --overall-duration <HH:MM:SS>

set -euo pipefail

# Get script directory and load shared utilities
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "${SCRIPT_DIR}/_shared_utilities.sh"

# Get THORG_ROOT (expect it to be set by caller, or derive from script path)
if [[ -z "${THORG_ROOT:-}" ]]; then
    THORG_ROOT="$(get_thorg_root_from_script_path "${BASH_SOURCE[0]}")"
    export THORG_ROOT
fi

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

write_section_header "Release Build Log Commit"

# ============================================================
# Constants
# ============================================================
COMMIT_HASH_LENGTH=15
BUILD_LOG_RELATIVE_PATH="source/tools/linux-build-scripts/build_log/build_log"

# ============================================================
# Helper Functions
# ============================================================

get_short_commit_hash() {
    local length="${1:?length required}"
    local full_hash
    full_hash=$(git rev-parse HEAD) || throw "Failed to get current commit hash"
    echo "${full_hash:0:${length}}"
}

format_build_log_entry() {
    local commit_hash="${1:?commit_hash required}"
    local kotlin_mp_result="${2:?kotlin_mp_result required}"
    local kotlin_mp_duration="${3:?kotlin_mp_duration required}"
    local vscode_result="${4:?vscode_result required}"
    local vscode_duration="${5:?vscode_duration required}"
    local overall_duration="${6:?overall_duration required}"

    local timestamp
    timestamp=$(date '+%Y-%m-%d %H:%M:%S')

    # Format: YYYY-MM-DD HH:MM:SS | <commit_hash> | KotlinMP:PASSED(HH:MM:SS) VSCode:PASSED(HH:MM:SS) | Total: HH:MM:SS
    echo "${timestamp} | ${commit_hash} | KotlinMP:${kotlin_mp_result}(${kotlin_mp_duration}) VSCode:${vscode_result}(${vscode_duration}) | Total: ${overall_duration}"
}

# ============================================================
# Main Logic
# ============================================================

# Track state for cleanup
original_branch=""
release_branch_name=""
operation_succeeded=false

cleanup_on_failure() {
    if [[ "${operation_succeeded}" != "true" && -n "${original_branch}" ]]; then
        echo "Restoring original branch: [${original_branch}]" >&2
        git checkout "${original_branch}" 2>/dev/null || true
    fi
}

trap cleanup_on_failure EXIT

cd "${THORG_ROOT}"

# Store original branch for restoration on failure
original_branch=$(git rev-parse --abbrev-ref HEAD) || throw "Failed to get current branch name"
echo "Original branch: [${original_branch}]"

# Step 1: Get short commit hash
echo "Getting current commit hash..."
short_commit_hash=$(get_short_commit_hash "${COMMIT_HASH_LENGTH}")
echo "Commit hash: [${short_commit_hash}]"

# Step 2: Create release branch (handle existing branch from previous run)
release_branch_name="${short_commit_hash}_linux_release"
echo "Creating release branch: [${release_branch_name}]"

# Check if branch already exists (from a previous failed run)
if git rev-parse --verify "${release_branch_name}" &>/dev/null; then
    echo "Release branch already exists from previous run, removing..."
    git branch -D "${release_branch_name}" || throw "Failed to delete existing release branch [${release_branch_name}]"
fi

git checkout -b "${release_branch_name}" || throw "Failed to create release branch [${release_branch_name}]"

# Step 3: Update build_log file
echo "Updating build_log..."
build_log_path="${THORG_ROOT}/${BUILD_LOG_RELATIVE_PATH}"
build_log_dir=$(dirname "${build_log_path}")

if [[ ! -d "${build_log_dir}" ]]; then
    mkdir -p "${build_log_dir}"
fi

log_entry=$(format_build_log_entry \
    "${short_commit_hash}" \
    "${KOTLIN_MP_RESULT}" \
    "${KOTLIN_MP_DURATION}" \
    "${VSCODE_RESULT}" \
    "${VSCODE_DURATION}" \
    "${OVERALL_DURATION}")

# Append to build_log (create if doesn't exist)
echo "${log_entry}" >> "${build_log_path}"
echo "Build log entry: [${log_entry}]"

# Step 4: Commit the build_log
echo "Committing build_log..."
git add "${build_log_path}" || throw "Failed to stage build_log"

commit_message="Linux pre-release build SUCCEEDED using_commit=[${short_commit_hash}]"
git commit -m "${commit_message}" || throw "Failed to commit build_log"

# Step 5: Fetch origin/master
echo "Fetching origin/master..."
git fetch origin master || throw "Failed to fetch origin/master"

# Step 6: Checkout master and merge the release branch
echo "Checking out master..."
git checkout master || throw "Failed to checkout master"

# Verify local master is in sync with origin/master (safe alternative to git reset --hard)
# This prevents accidental loss of unpushed commits or uncommitted changes
local_master_sha=$(git rev-parse master)
remote_master_sha=$(git rev-parse origin/master)
if [[ "${local_master_sha}" != "${remote_master_sha}" ]]; then
    throw "Local master [${local_master_sha}] differs from origin/master [${remote_master_sha}]. Please sync manually before running release."
fi
echo "Master is in sync with origin/master"

echo "Merging release branch into master..."
git merge "${release_branch_name}" -m "Merge ${release_branch_name} into master" || throw "Failed to merge release branch into master"

# Step 7: Push origin/master
echo "Pushing to origin/master..."
git push origin master || throw "Failed to push to origin/master"

# Step 8: Clean up temporary release branch
echo "Cleaning up release branch..."
git branch -d "${release_branch_name}" || {
    echo "Warning: Failed to delete release branch [${release_branch_name}]" >&2
    # Non-fatal: branch deletion failure doesn't affect the release
}

operation_succeeded=true

echo ""
echo -e "\033[32mRelease build log committed and pushed successfully.\033[0m"
echo "Commit: [${short_commit_hash}]"
exit 0
