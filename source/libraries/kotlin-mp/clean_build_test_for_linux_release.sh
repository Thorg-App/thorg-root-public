#!/usr/bin/env bash

# Runs clean build and all tests for Linux pre-release validation.
#
# This script performs a full clean build and runs all Kotlin-MP tests including:
# - Unit tests
# - Integration tests
# - Load integration tests
#
# EXCLUDES:
# - Percentile load tests (too time-consuming for pre-release)
# - Endurance tests (too time-consuming for pre-release)
#
# Designed to be called from the orchestration script:
# build_and_run_thorg_tests_on_linux_prior_to_release.sh

set -euo pipefail

echo "========================================"
echo "Kotlin-MP - Linux Pre-Release Build"
echo "========================================"
echo ""

# Configure test environment variables
echo "Configuring test environment..."
export ASGARD_RUN_INTEG_TESTS="true"
export ASGARD_RUN_LOAD_INTEG_TESTS="true"
export ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS="false"
export ASGARD_RUN_ENDURANCE_TESTS="false"

# Set THORG_KOTLIN_MP_ROOT to current directory (kotlin-mp location)
export THORG_KOTLIN_MP_ROOT="$(pwd)"

# Set Chrome environment for JS browser tests (Karma)
source ./_set_chrome_env_for_js_tests.sh || exit 1

echo "  THORG_KOTLIN_MP_ROOT=[${THORG_KOTLIN_MP_ROOT}]"
echo "  ASGARD_RUN_INTEG_TESTS=[${ASGARD_RUN_INTEG_TESTS}]"
echo "  ASGARD_RUN_LOAD_INTEG_TESTS=[${ASGARD_RUN_LOAD_INTEG_TESTS}]"
echo "  ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS=[${ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS}] (excluded)"
echo "  ASGARD_RUN_ENDURANCE_TESTS=[${ASGARD_RUN_ENDURANCE_TESTS}] (excluded)"
echo ""

# Track timing
start_time=$(date +%s)

# Split clean and build into separate Gradle invocations to work around Kover + Gradle 8.12 bug
# See: https://github.com/Kotlin/kotlinx-kover/issues/721
echo "[1/2] Running: ./gradlew clean --no-daemon"
eai2 ./gradlew clean --no-daemon

echo "[2/2] Running: ./gradlew build --parallel --no-daemon"
eai2 ./gradlew build --parallel --no-daemon

end_time=$(date +%s)
duration=$((end_time - start_time))
hours=$((duration / 3600))
minutes=$(((duration % 3600) / 60))
seconds=$((duration % 60))
duration_formatted=$(printf "%02d:%02d:%02d" "${hours}" "${minutes}" "${seconds}")

echo ""
echo -e "\033[32m========================================\033[0m"
echo -e "\033[32mKOTLIN-MP BUILD SUCCEEDED\033[0m"
echo -e "\033[32mDuration: ${duration_formatted}\033[0m"
echo -e "\033[32m========================================\033[0m"

exit 0
