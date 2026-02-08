# Completed: Add CHROME_BIN Environment Variable to CI Configuration

**Branch:** `windows-fix-from-windows-split`
**Date:** 2026-01-26

---

## What was done

- Added `CHROME_BIN` environment variable to Windows Jenkins CI configuration
- Added `CHROME_BIN` environment variable to macOS Jenkins CI configuration
- Preserved existing `CHROMIUM_BIN` for backward compatibility
- Added explanatory comments clarifying which launcher uses which variable

---

## Files modified

### 1. `/usr/local/workplace/mirror/thorg-root-mirror-1/windows.Jenkinsfile`

Added `CHROME_BIN` alongside existing `CHROMIUM_BIN` in the environment block:

```groovy
environment {
    THORG_ROOT = "${WORKSPACE}"
    THORG_KOTLIN_MP_ROOT = "${WORKSPACE}/source/libraries/kotlin-mp"
    THORG_VSCODE_ROOT = "${WORKSPACE}/source/app/thorg-vscode"
    // Needed for execution of browser tests (ChromeHeadless uses CHROME_BIN, ChromiumHeadless uses CHROMIUM_BIN)
    CHROMIUM_BIN = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
    CHROME_BIN = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
}
```

### 2. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/tools/jenkins/pipeline/_jenkins_env_source.sh`

Added `CHROME_BIN` alongside existing `CHROMIUM_BIN`:

```bash
# Needed for execution of browser tests (ChromeHeadless uses CHROME_BIN, ChromiumHeadless uses CHROMIUM_BIN)
export CHROMIUM_BIN="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
export CHROME_BIN="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
```

---

## Tests

No automated tests needed for environment variable additions. The changes can be verified by:
1. Running the Windows Jenkins build
2. Running the macOS Jenkins build
3. Confirming browser tests execute successfully on both platforms

---

## Notes

- **Backward Compatibility:** Both `CHROMIUM_BIN` and `CHROME_BIN` are now set to maintain backward compatibility. The new Karma configuration uses `ChromeHeadless` (which reads `CHROME_BIN`), but keeping `CHROMIUM_BIN` allows reverting if needed.

- **Technical Background:** The `karma-chrome-launcher` npm package uses different environment variables depending on the launcher:
  - `ChromiumHeadless` launcher reads `CHROMIUM_BIN`
  - `ChromeHeadless` launcher reads `CHROME_BIN`

- **Comment Added:** Added explanatory comments to both files clarifying which environment variable is used by which launcher, making future maintenance easier.

---

## Related Review

See: `.ai_out/windows-build-fix/windows-fix-from-windows-split/IMPLEMENTATION_REVIEWER__PUBLIC.md`
