#!/usr/bin/env bash
set -euo pipefail

# Get bump type from argument
BUMP_TYPE="${1:-}"

# Validate bump type argument
if [[ ! "${BUMP_TYPE}" =~ ^(patch|minor|major)$ ]]; then
  echo "ERROR: Invalid or missing bump type: '${BUMP_TYPE}'" >&2
  echo "Usage: $0 <patch|minor|major>" >&2
  echo "" >&2
  echo "Examples:" >&2
  echo "  $0 patch  # 0.0.1 -> 0.0.2" >&2
  echo "  $0 minor  # 0.0.1 -> 0.1.0" >&2
  echo "  $0 major  # 0.0.1 -> 1.0.0" >&2
  exit 1
fi

# Get script directory (where version.txt lives)
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VERSION_FILE="${THORG_KOTLIN_MP_ROOT}/kotlin-jvm/thorgServer/src/main/resources/version.txt"

# Validate version file exists
if [[ ! -f "${VERSION_FILE}" ]]; then
  echo "ERROR: version.txt not found at ${VERSION_FILE}" >&2
  exit 1
fi

# Read current version
CURRENT_VERSION=$(cat "${VERSION_FILE}")

# Validate version format (MAJOR.MINOR.PATCH)
if ! [[ "${CURRENT_VERSION}" =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)$ ]]; then
  echo "ERROR: Invalid version format in ${VERSION_FILE}: ${CURRENT_VERSION}" >&2
  echo "Expected format: MAJOR.MINOR.PATCH (e.g., 0.0.1)" >&2
  exit 1
fi

# Extract version components
MAJOR="${BASH_REMATCH[1]}"
MINOR="${BASH_REMATCH[2]}"
PATCH="${BASH_REMATCH[3]}"

# Bump version based on type
case "${BUMP_TYPE}" in
  patch)
    NEW_PATCH=$((PATCH + 1))
    NEW_VERSION="${MAJOR}.${MINOR}.${NEW_PATCH}"
    ;;
  minor)
    NEW_MINOR=$((MINOR + 1))
    NEW_VERSION="${MAJOR}.${NEW_MINOR}.0"
    ;;
  major)
    NEW_MAJOR=$((MAJOR + 1))
    NEW_VERSION="${NEW_MAJOR}.0.0"
    ;;
esac

# Atomic write: write to temp file, then move
TEMP_FILE="${VERSION_FILE}.tmp"
echo "${NEW_VERSION}" > "${TEMP_FILE}"
mv "${TEMP_FILE}" "${VERSION_FILE}"

echo "Version bumped (${BUMP_TYPE}): ${CURRENT_VERSION} -> ${NEW_VERSION}"
