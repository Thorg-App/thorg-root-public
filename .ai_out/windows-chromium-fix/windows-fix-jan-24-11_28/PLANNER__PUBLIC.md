# Planner Public Context: Windows ChromiumHeadless Fix

## Summary of Findings

### Root Cause
The Kotlin MP browser tests use Karma with ChromiumHeadless. When Chrome is not found:
1. Karma retries 3 times to start ChromiumHeadless
2. Each retry has a long timeout (configurable, but defaults are high)
3. Result: ~1h44m build time instead of ~10-15m

### Current State
- `clean_build_test_for_windows_release.ps1` already has CHROMIUM_BIN logic but only **warns** instead of **failing**
- `karma.config.d/default.js` uses Linux-style `/tmp/` path which does not work on Windows
- Build box setup does NOT install Chrome (assumes pre-installed)

### Key Files for Implementation
| File | Change Needed |
|------|---------------|
| `/source/libraries/kotlin-mp/clean_build_test_for_windows_release.ps1` | Add fail-fast, check multiple paths |
| `/source/libraries/kotlin-mp/karma.config.d/default.js` | Use os.tmpdir() for cross-platform |

## Recommended Approach

**Phase 1**: Fix fail-fast in PowerShell (check multiple paths, error if not found)
**Phase 2**: Fix karma.config.d to use cross-platform temp directory
**Phase 3** (optional): Add Chrome to build box setup via Chocolatey

## Key Technical Details

### Chrome Paths to Check (in order)
1. `C:\Program Files\Google\Chrome\Application\chrome.exe`
2. `C:\Program Files (x86)\Google\Chrome\Application\chrome.exe`
3. `$env:LOCALAPPDATA\Google\Chrome\Application\chrome.exe`
4. `C:\ProgramData\chocolatey\lib\GoogleChrome\tools\chrome.exe`

### Karma Config Fix
Replace:
```javascript
const userDataDir = `/tmp/karma-chromium-${karmaId}`;
```
With:
```javascript
const os = require('os');
const path = require('path');
const userDataDir = path.join(os.tmpdir(), `karma-chromium-${karmaId}`);
```

## Acceptance Criteria
1. Build fails fast (seconds, not hours) if Chrome not found
2. Clear error message showing all paths checked
3. Cross-platform temp directory works on Windows and Linux
4. Existing Jenkins pipeline continues to work
