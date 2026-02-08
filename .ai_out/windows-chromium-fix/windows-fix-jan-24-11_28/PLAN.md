# Implementation Plan: Fix Windows ChromiumHeadless Browser Startup

## Problem Understanding

### Goal
Fix the Windows build to properly configure Chrome/Chromium for Kotlin JS browser tests, reducing build time from ~1 hour 44 minutes to ~10-15 minutes.

### Root Cause Analysis
The Kotlin MP browser tests use Karma with ChromiumHeadless for browser-based JS testing. When `CHROMIUM_BIN` is not set to a valid Chrome executable, Karma attempts to start ChromiumHeadless 3 times (retry mechanism), fails, and either:
1. Times out waiting for the browser (causing massive delays)
2. Continues without running browser tests (incomplete test coverage)

### Current State

**Existing Configuration (partial fix already in place):**
- `clean_build_test_for_windows_release.ps1` (lines 46-53) already attempts to set `CHROMIUM_BIN`:
  ```powershell
  $chromePath = "C:\Program Files\Google\Chrome\Application\chrome.exe"
  if (Test-Path $chromePath) {
      $env:CHROMIUM_BIN = $chromePath
      $env:CHROME_BIN = $chromePath
      Write-Host "  CHROMIUM_BIN=[$($env:CHROMIUM_BIN)]" -ForegroundColor Gray
  } else {
      Write-Host "  WARNING: Chrome not found at [$chromePath]" -ForegroundColor Yellow
  }
  ```

**Problem with Current Approach:**
1. **Only warns** but does not fail fast when Chrome is missing
2. **Hardcoded path** - does not check alternative installation locations
3. **No Chrome installation** in the build box setup scripts
4. **Inconsistent** with Jenkins pipeline which sets `CHROMIUM_BIN` at pipeline level

**Key Files:**
| File | Purpose |
|------|---------|
| `/source/libraries/kotlin-mp/clean_build_test_for_windows_release.ps1` | Sets CHROMIUM_BIN, runs Gradle build |
| `/source/libraries/kotlin-mp/karma.config.d/default.js` | Karma config with --no-sandbox flags |
| `/source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1` | Install dependencies (no Chrome) |
| `/windows.Jenkinsfile` | Jenkins pipeline with CHROMIUM_BIN at env level |

### Constraints
- Chrome is expected to be pre-installed on Windows (not via Chocolatey in setup scripts)
- Karma uses `ChromiumHeadless` launcher which looks for `CHROMIUM_BIN` environment variable
- The karma.config.d/default.js uses Linux-style `/tmp/` paths which will fail on Windows

---

## High-Level Architecture

### Data Flow
```
User runs build script
  -> clean_build_test_for_windows_release.ps1
    -> Validates Chrome exists at expected path(s)
    -> Sets CHROMIUM_BIN environment variable
    -> Runs Gradle build
      -> jsTest task invokes Karma
        -> Karma reads CHROMIUM_BIN
        -> Karma launches Chrome with flags from karma.config.d/default.js
```

### Key Interface: CHROMIUM_BIN
The `CHROMIUM_BIN` environment variable is the contract between the build scripts and Karma. Karma's `karma-chrome-launcher` package respects this variable to find Chrome.

---

## Implementation Phases

### Phase 1: Fix Fail-Fast Behavior in PowerShell Script

**Goal:** Ensure the build fails immediately with a clear error if Chrome is not found, rather than timing out after 3 retry attempts.

**Components Affected:**
- `/source/libraries/kotlin-mp/clean_build_test_for_windows_release.ps1`

**Key Steps:**
1. Change the Chrome-not-found behavior from warning to error
2. Add support for multiple common Chrome installation paths
3. Exit with non-zero code when Chrome is not found

**Candidate Chrome Paths (in order of preference):**
1. `C:\Program Files\Google\Chrome\Application\chrome.exe` (Standard 64-bit)
2. `C:\Program Files (x86)\Google\Chrome\Application\chrome.exe` (32-bit on 64-bit Windows)
3. `$env:LOCALAPPDATA\Google\Chrome\Application\chrome.exe` (User-level install)
4. Chocolatey path: `C:\ProgramData\chocolatey\lib\GoogleChrome\tools\chrome.exe` (if installed via choco)

**Pseudocode:**
```
Define $chromePaths as array of candidate paths
For each path in $chromePaths:
    If path exists:
        Set $chromePath = path
        Break
If $chromePath is null:
    Print error with all checked paths
    Exit 1
Set CHROMIUM_BIN and CHROME_BIN to $chromePath
```

**Dependencies:** None

**Verification:**
1. Run script on Windows with Chrome installed -> should set CHROMIUM_BIN and continue
2. Run script on Windows without Chrome (rename chrome.exe) -> should fail with clear error

---

### Phase 2: Fix Karma Config for Windows Temp Directory

**Goal:** Ensure the Karma custom launcher uses a Windows-compatible temp directory path.

**Components Affected:**
- `/source/libraries/kotlin-mp/karma.config.d/default.js`

**Key Steps:**
1. Replace hardcoded `/tmp/` path with cross-platform temp directory resolution
2. Use Node.js `os.tmpdir()` which returns appropriate path for the platform

**Current Code (Linux-only):**
```javascript
const userDataDir = `/tmp/karma-chromium-${karmaId}`;
```

**Updated Approach:**
```javascript
const os = require('os');
const path = require('path');
const userDataDir = path.join(os.tmpdir(), `karma-chromium-${karmaId}`);
```

**Dependencies:** None

**Verification:**
1. On Linux: `os.tmpdir()` returns `/tmp` -> works as before
2. On Windows: `os.tmpdir()` returns `C:\Users\<user>\AppData\Local\Temp` -> now works

---

### Phase 3: Add Chrome Installation to Build Box Setup (Optional/Recommended)

**Goal:** Ensure Chrome is installed as part of the build box setup for consistency and reproducibility.

**Components Affected:**
- `/source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1`
- New file: `/source/tools/windows_build_box/setup_box/impl/Install-Chrome.ps1`

**Key Steps:**
1. Create `Install-Chrome.ps1` script that:
   - Checks if Chrome is already installed at standard paths
   - If not installed, installs via Chocolatey: `choco install googlechrome -y`
2. Add Chrome installation step to `setup_windows_build_box.ps1`

**Pseudocode for Install-Chrome.ps1:**
```
$chromePaths = @(
    "C:\Program Files\Google\Chrome\Application\chrome.exe",
    "$env:LOCALAPPDATA\Google\Chrome\Application\chrome.exe"
)

$chromeInstalled = $false
foreach ($path in $chromePaths) {
    if (Test-Path $path) {
        $chromeInstalled = $true
        Write-Host "Chrome already installed at: $path"
        break
    }
}

if (-not $chromeInstalled) {
    Write-Host "Installing Google Chrome via Chocolatey..."
    choco install googlechrome -y
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Failed to install Chrome"
        exit 1
    }
}
exit 0
```

**Dependencies:** Phase 1 and Phase 2

**Verification:**
1. Run setup on box without Chrome -> Chrome should be installed
2. Run setup on box with Chrome -> should skip installation

---

## Technical Considerations

### Error Handling Strategy
- **Fail fast**: If Chrome is not found, exit immediately with clear error message listing all paths checked
- **Informative errors**: Include the exact paths checked and suggestions for resolution

### Performance Considerations
- No performance impact - this is configuration/setup code, not runtime code
- Build time should decrease from ~1h44m to ~10-15m once Chrome is properly configured

### Security Implications
- Using `--no-sandbox` flag in Karma config is acceptable for CI environments but should not be used in production browser contexts
- No credentials or secrets are involved in this fix

---

## Testing Strategy

### Key Scenarios to Test
1. **Happy path**: Chrome installed at standard path -> build succeeds
2. **User-level install**: Chrome installed in user AppData -> build succeeds
3. **Chocolatey install**: Chrome installed via choco -> build succeeds
4. **No Chrome**: Chrome not installed -> build fails fast with clear error
5. **Cross-platform temp**: Karma launches on both Windows and Linux

### Integration Points Requiring Tests
- Karma actually launches Chrome and runs tests
- Environment variable propagation from PowerShell to Gradle to Karma

### Edge Cases
- Path with spaces (Program Files) - already handled by PowerShell
- Multiple Chrome versions installed - first found wins (acceptable)
- Chrome installed but not on PATH - handled by explicit path check

---

## Acceptance Criteria

1. **CHROMIUM_BIN Validation**: Build fails fast (within seconds) if Chrome is not found, with a clear error message showing all paths checked
2. **Windows Temp Dir**: Karma config uses `os.tmpdir()` for cross-platform compatibility
3. **Multiple Paths**: Script checks at least 3 common Chrome installation locations
4. **Existing Behavior Preserved**: If Chrome is found, behavior is unchanged (CHROMIUM_BIN set, build continues)
5. **Jenkins Compatibility**: Changes do not break Jenkins pipeline (which sets CHROMIUM_BIN at pipeline level)

---

## Open Questions / Decisions Needed

### Q1: Should Chrome installation be mandatory in setup?
**Recommendation:** Yes, add Chrome to `setup_windows_build_box.ps1` for reproducibility. However, this could be deferred to Phase 3 if the user wants a minimal initial fix.

### Q2: Should we add Chrome path to Windows PATH?
**Recommendation:** No. Setting `CHROMIUM_BIN` explicitly is cleaner and more explicit. Adding to PATH could cause unintended side effects.

### Q3: Should we support custom Chrome paths via environment variable?
**Recommendation:** Consider supporting an override like `THORG_CHROME_PATH`. However, YAGNI applies here - the standard paths should cover 99% of cases. Defer unless needed.

---

## Summary: Recommended Approach (Pareto 80/20)

**Minimum Viable Fix (Phases 1 + 2):**
1. Update `clean_build_test_for_windows_release.ps1` to:
   - Check multiple Chrome paths
   - **Fail fast** with clear error if Chrome not found
2. Update `karma.config.d/default.js` to use `os.tmpdir()` for cross-platform temp directory

**This delivers 80% of the value:**
- Eliminates the 1h44m timeout by failing fast
- Provides clear error message for debugging
- Fixes cross-platform temp directory issue
- Does NOT require changes to setup scripts or Jenkinsfile

**Optional Enhancement (Phase 3):**
- Add Chrome installation to build box setup for reproducibility
- This can be done later as an incremental improvement
