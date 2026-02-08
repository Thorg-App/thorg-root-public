# Planner Private Context: Windows ChromiumHeadless Fix

## Research Completed

### Files Examined
- `/source/tools/windows-build-scripts/impl/run_kotlin_mp_tests.ps1` - Delegates to kotlin-mp script
- `/source/libraries/kotlin-mp/clean_build_test_for_windows_release.ps1` - **KEY FILE**: Has partial CHROMIUM_BIN logic
- `/source/tools/windows-build-scripts/impl/run_build_box_setup.ps1` - Delegates to setup script
- `/source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1` - Installs: Chocolatey, Git, Java, Node (NO Chrome)
- `/source/tools/jenkins_windows/setup/box/1-Setup-Box.ps1` - Adds OpenSSH to shared setup
- `/source/libraries/kotlin-mp/karma.config.d/default.js` - Custom Karma config with Linux-only temp path
- `/source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.kotlin-multiplatform-with-shared-js.gradle.kts` - Uses useChromiumHeadless()
- `/windows.Jenkinsfile` - Sets CHROMIUM_BIN at pipeline environment level
- `/source/tools/jenkins/pipeline/_jenkins_env_source.sh` - Mac Jenkins sets CHROMIUM_BIN to macOS Chrome path

### Key Insight: Existing Partial Fix
The `clean_build_test_for_windows_release.ps1` already has CHROMIUM_BIN logic (lines 46-53):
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

**Problem**: It only warns, does not fail fast!

### Key Insight: Windows Temp Directory
The `karma.config.d/default.js` uses:
```javascript
const userDataDir = `/tmp/karma-chromium-${karmaId}`;
```

On Windows, `/tmp/` does not exist. Need to use `os.tmpdir()` for cross-platform compatibility.

### Verification: Jenkins Pipeline
The `windows.Jenkinsfile` sets CHROMIUM_BIN at pipeline level:
```groovy
environment {
    CHROMIUM_BIN = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
}
```

This means Jenkins already handles CHROMIUM_BIN, but the standalone Windows build script does not fail fast.

## Notes for Future Reference

### Why No Chrome in Setup Scripts?
The setup scripts install via Chocolatey (Git, Java, Node) but NOT Chrome. This is likely because:
1. Chrome is commonly pre-installed on Windows dev machines
2. Chrome auto-updates which can cause version drift
3. Avoiding bloat in CI environments

However, for reproducibility, adding Chrome via Chocolatey is recommended:
```powershell
choco install googlechrome -y
```

### Karma Chrome Launcher Behavior
The `karma-chrome-launcher` package looks for CHROMIUM_BIN (or CHROME_BIN) environment variable. If not set, it falls back to:
1. ChromiumHeadless launcher looks for Chromium binary
2. Tries multiple common paths
3. Has retry mechanism with timeouts

The long build time (~1h44m) suggests the timeout is very long or there are multiple retries with long waits between them.

## Open Items for Implementor

1. **Test the fix on actual Windows**: Verify Chrome paths are correct
2. **Consider Chocolatey path**: If Chrome is installed via choco, the path may be different
3. **Consider user-level install**: Some users install Chrome per-user, not system-wide
