# Windows Pre-Release Test Script: THORG_ROOT Fix

## Summary

Fixed the Windows pre-release test script (`build_and_run_thorg_tests_on_windows_prior_to_release.ps1`) to properly set `THORG_ROOT` as an environment variable that child processes can access, and added validation for the thorg root directory.

## What Was Changed

### 1. Added Thorg Root Directory Validation (Lines 37-44)

Added a check that verifies the `thorg_root_marker` file exists in the script's directory before proceeding:

```powershell
# Verify we're in a valid thorg root directory
$markerFile = Join-Path $ScriptDir "thorg_root_marker"
if (-not (Test-Path $markerFile)) {
    Write-Host "ERROR: Not a valid thorg root directory." -ForegroundColor Red
    Write-Host "Expected marker file not found: [$markerFile]" -ForegroundColor Red
    Write-Host "Please run this script from the thorg repository root." -ForegroundColor Yellow
    exit 1
}
```

### 2. Changed THORG_ROOT to Environment Variable (Line 47)

Changed from PowerShell variable to environment variable:

**Before:**
```powershell
$THORG_ROOT = $ScriptDir
```

**After:**
```powershell
$env:THORG_ROOT = $ScriptDir
```

### 3. Updated All References

Updated all references throughout the script from `$THORG_ROOT` to `$env:THORG_ROOT` (lines 54, 79, 119, 147).

## Why This Fixes the Problem

In PowerShell:
- `$THORG_ROOT = value` creates a **PowerShell variable** - only visible within the current PowerShell session
- `$env:THORG_ROOT = value` sets an **environment variable** - inherited by all child processes

When the script calls child processes (like Gradle via the test scripts), those processes need `THORG_ROOT` as an environment variable to access it. The Gradle build was failing with "Environment variable THORG_ROOT is not set" because Gradle (a child process) could not see the PowerShell-only variable.

## Files Modified

- `/usr/local/workplace/mirror/thorg-root-mirror-3/build_and_run_thorg_tests_on_windows_prior_to_release.ps1`

## Testing Notes

This change cannot be tested on this Linux machine as the script is designed for Windows only (it checks for `$env:OS -eq "Windows_NT"` or `$IsWindows` and exits early if not on Windows). However, the fix follows standard PowerShell patterns for environment variable handling.
