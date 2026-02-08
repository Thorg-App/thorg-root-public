#!/bin/bash
# Script to remove iOS source directories from kotlin-mp
# Review the directories below before running with --execute

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "=== iOS directories to be removed ==="
echo ""

# Find all iOS-related directories (iosMain, iosTest, iosX64Main, etc.)
IOS_DIRS=$(fd -t d "^ios" . | grep -E "src/ios" || true)

if [ -z "$IOS_DIRS" ]; then
    echo "No iOS directories found."
    exit 0
fi

echo "$IOS_DIRS"
echo ""
echo "Total: $(echo "$IOS_DIRS" | wc -l) directories"
echo ""

if [ "${1:-}" = "--execute" ]; then
    echo "=== Removing directories ==="
    echo "$IOS_DIRS" | while read -r dir; do
        echo "Removing: $dir"
        rm -rf "$dir"
    done
    echo ""
    echo "Done. iOS directories have been removed."
else
    echo "=== DRY RUN ==="
    echo "Run with --execute to actually remove these directories:"
    echo "  ./remove_ios_directories.sh --execute"
fi
