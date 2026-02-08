#!/usr/bin/env bash

# Sets CHROME_BIN environment variable for Karma JS browser tests.
# ChromeHeadless launcher requires CHROME_BIN to be set.
#
# Usage: source this script before running gradle build/test with JS targets.
#
# Behavior:
# - If CHROME_BIN is already set and valid, uses it as-is
# - If CHROMIUM_BIN is set and valid, uses it for CHROME_BIN
# - Otherwise, searches common Chrome/Chromium installation paths
# - Exits with error if no Chrome installation is found

_set_chrome_env_for_js_tests() {
    # If CHROME_BIN is already set and valid, nothing to do
    if [[ -n "${CHROME_BIN:-}" && -x "${CHROME_BIN}" ]]; then
        echo "  Using existing CHROME_BIN=[${CHROME_BIN}]"
        return 0
    fi

    # If CHROMIUM_BIN is set and valid, use it for CHROME_BIN
    if [[ -n "${CHROMIUM_BIN:-}" && -x "${CHROMIUM_BIN}" ]]; then
        export CHROME_BIN="${CHROMIUM_BIN}"
        echo "  Using CHROMIUM_BIN for CHROME_BIN=[${CHROME_BIN}]"
        return 0
    fi

    # Check multiple common Chrome installation paths (in order of preference)
    local chrome_paths=(
        # Linux paths
        "/usr/bin/chromium"
        "/usr/bin/chromium-browser"
        "/usr/bin/google-chrome"
        "/usr/bin/google-chrome-stable"
        "/snap/bin/chromium"
        # macOS paths
        "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
        "/Applications/Chromium.app/Contents/MacOS/Chromium"
    )

    local found_chrome_path=""
    for candidate_path in "${chrome_paths[@]}"; do
        if [[ -x "${candidate_path}" ]]; then
            found_chrome_path="${candidate_path}"
            break
        fi
    done

    if [[ -n "${found_chrome_path}" ]]; then
        export CHROMIUM_BIN="${found_chrome_path}"
        export CHROME_BIN="${found_chrome_path}"
        echo "  CHROME_BIN=[${CHROME_BIN}]"
        return 0
    fi

    # Chrome not found - print error and return failure
    echo ""
    echo "========================================"
    echo "ERROR: Chrome/Chromium not found"
    echo "========================================"
    echo ""
    echo "Chrome or Chromium is required for Karma browser tests (jsTest)."
    echo "Checked the following paths:"
    for candidate_path in "${chrome_paths[@]}"; do
        echo "  - [${candidate_path}]"
    done
    echo ""
    echo "Please install Chrome or Chromium and try again."
    echo "  On Fedora/RHEL: sudo dnf install chromium"
    echo "  On Ubuntu/Debian: sudo apt install chromium-browser"
    echo "  On macOS: brew install --cask google-chrome"
    echo ""
    return 1
}

# Run the function when sourced
_set_chrome_env_for_js_tests
