#!/usr/bin/env bash

# Runs clean build and all tests for VSCode extension Linux pre-release validation.
#
# This script performs a full clean build and runs all VSCode extension tests including:
# - Unit tests
# - Integration tests
# - Load tests
#
# Uses the node gradle.js pattern matching build.sh for consistency.
#
# Designed to be called from the orchestration script:
# build_and_run_thorg_tests_on_linux_prior_to_release.sh

set -euo pipefail

echo "========================================"
echo "VSCode Extension - Linux Pre-Release Build"
echo "========================================"
echo ""

# Track timing
start_time=$(date +%s)

# Step 1: Clean all
echo "[1/6] Running: node gradle.js cleanAll"
eai2 node gradle.js cleanAll
echo "[1/6] cleanAll completed."
echo ""

# Step 2: Copy Kotlin artifacts
echo "[2/6] Running: node gradle.js copyKotlinArtifacts"
eai2 node gradle.js copyKotlinArtifacts
echo "[2/6] copyKotlinArtifacts completed."
echo ""

# Step 3: npm install
echo "[3/6] Running: npm install"
eai2 npm install
echo "[3/6] npm install completed."
echo ""

# Step 4: npm run compile
echo "[4/6] Running: npm run compile"
eai2 npm run compile
echo "[4/6] npm run compile completed."
echo ""

# Step 5: npm run testAll
echo "[5/6] Running: npm run testAll"
eai2 npm run testAll
echo "[5/6] npm run testAll completed."
echo ""

# Step 6: Stop Gradle daemon to ensure no background processes
echo "[6/6] Stopping Gradle daemon..."
node gradle.js --stop 2>/dev/null || true
echo "[6/6] Gradle daemon stopped."

end_time=$(date +%s)
duration=$((end_time - start_time))
hours=$((duration / 3600))
minutes=$(((duration % 3600) / 60))
seconds=$((duration % 60))
duration_formatted=$(printf "%02d:%02d:%02d" "${hours}" "${minutes}" "${seconds}")

echo ""
echo -e "\033[32m========================================\033[0m"
echo -e "\033[32mVSCODE EXTENSION BUILD SUCCEEDED\033[0m"
echo -e "\033[32mDuration: ${duration_formatted}\033[0m"
echo -e "\033[32m========================================\033[0m"

exit 0
