# Implementation Review: Windows Build Fix (Chromium to Chrome)

**Branch:** `windows-fix-from-windows-split`
**Reviewer:** Claude Opus 4.5
**Date:** 2026-01-26
**Iteration:** 2

---

## 1. Summary of Changes

The changes switch the Karma test runner configuration from Chromium to Chrome browser across all platforms.

### Files Modified (Full Change Set vs master)

| File | Change |
|------|--------|
| `source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.kotlin-multiplatform-with-shared-js.gradle.kts` | `useChromiumHeadless()` to `useChromeHeadless()` with comments |
| `source/libraries/kotlin-mp/karma.config.d/default.js` | Launcher rename, Chrome-specific flags, updated comments |
| `windows.Jenkinsfile` | Added `CHROME_BIN` environment variable |
| `source/tools/jenkins/pipeline/_jenkins_env_source.sh` | Added `CHROME_BIN` environment variable |

---

## 2. Critical Issues Status

### CRITICAL-1: Windows Jenkins CI - RESOLVED

**Previous Issue:** `windows.Jenkinsfile` only set `CHROMIUM_BIN`, but `ChromeHeadless` launcher requires `CHROME_BIN`.

**Fix Applied:**
```groovy
// Needed for execution of browser tests (ChromeHeadless uses CHROME_BIN, ChromiumHeadless uses CHROMIUM_BIN)
CHROMIUM_BIN = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
CHROME_BIN = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
```

**Assessment:** Correctly addressed. Both variables are now set, and the comment explains the relationship between launcher types and environment variables.

### CRITICAL-2: macOS Jenkins CI - RESOLVED

**Previous Issue:** `_jenkins_env_source.sh` only set `CHROMIUM_BIN`, but `ChromeHeadless` launcher requires `CHROME_BIN`.

**Fix Applied:**
```bash
# Needed for execution of browser tests (ChromeHeadless uses CHROME_BIN, ChromiumHeadless uses CHROMIUM_BIN)
export CHROMIUM_BIN="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
export CHROME_BIN="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
```

**Assessment:** Correctly addressed. Both variables are now exported, and the comment is consistent with the Jenkinsfile comment.

---

## 3. Code Quality Assessment

### Positive Aspects

1. **Consistent comments:** The same explanatory comment pattern is used in both files, making the relationship between launchers and environment variables clear.

2. **Backward compatibility:** Keeping `CHROMIUM_BIN` alongside `CHROME_BIN` provides safety if any other tools or scripts reference the old variable.

3. **Complete change set:** All four files that need updating for this change are now properly modified:
   - Gradle build script (the trigger)
   - Karma config (the launcher definition)
   - Windows Jenkinsfile (CI env vars)
   - Jenkins env source (macOS CI env vars)

4. **The `--headless=new` flag:** Good addition for Chrome 112+ compatibility with the new headless mode.

### Verification Checklist

| File | Sets `CHROME_BIN` | Status |
|------|-------------------|--------|
| `windows.Jenkinsfile` | Yes | OK |
| `_jenkins_env_source.sh` | Yes | OK |
| `clean_build_test_for_windows_release.ps1` | Yes (pre-existing) | OK |
| `clean_build_test_for_linux_release.sh` | Yes (pre-existing) | OK |
| Docker Dockerfile | Yes (pre-existing) | OK |

---

## 4. Remaining Issues

### CRITICAL Issues

None.

### IMPORTANT Issues

None.

### Suggestions

**SUGGESTION-1: Consider removing CHROMIUM_BIN in a follow-up cleanup**

The `CHROMIUM_BIN` variable is no longer used by the codebase. In a future cleanup PR, consider removing it from all files to reduce confusion. However, this is not blocking for the current change.

---

## 5. Verdict

**APPROVE**

All critical issues from the previous review have been properly addressed. The implementation is now complete and consistent across all platforms:

1. Windows Jenkins CI will work (has `CHROME_BIN`)
2. macOS Jenkins CI will work (has `CHROME_BIN`)
3. Linux local builds will work (already had `CHROME_BIN`)
4. Windows local builds will work (already had `CHROME_BIN`)
5. Docker dev container will work (already had `CHROME_BIN`)

The comments are clear and consistent, explaining the relationship between Chrome/Chromium launchers and their respective environment variables.

---

## 6. Files Reviewed

| File | Status |
|------|--------|
| `source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.kotlin-multiplatform-with-shared-js.gradle.kts` | OK |
| `source/libraries/kotlin-mp/karma.config.d/default.js` | OK |
| `windows.Jenkinsfile` | OK (fixed) |
| `source/tools/jenkins/pipeline/_jenkins_env_source.sh` | OK (fixed) |

---

## Summary

The Windows build fix is now complete. The change from `useChromiumHeadless()` to `useChromeHeadless()` is properly supported by all CI and local build configurations. Both critical issues identified in the first review iteration have been correctly resolved by adding the `CHROME_BIN` environment variable where it was missing.

**Ready to merge.**
