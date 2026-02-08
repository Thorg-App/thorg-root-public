#!/usr/bin/env bash
# Sanity check for thorg-vscode development environment.
#
# Validates:
# - Server JAR is present
# - Kotlin JS libs are present
# - DevCli JAR is present
# - Basic server client functionality works (shallow check tests)
#
# Run this after pulling changes or before full test runs to catch issues early.

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo.green "Running sanity check..."
eai2_capture_out ./gradlew sanityCheck "$@"
