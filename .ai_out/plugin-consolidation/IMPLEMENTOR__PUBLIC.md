# Plugin Consolidation - Implementation Summary

## Overview
Consolidated Jenkins plugin management to eliminate duplication between installation and verification logic.

## Changes Made

### Single Source of Truth
Created `$REQUIRED_PLUGINS` array in `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/3-Create-ThorgCI-Job.ps1` (lines 13-19):
```powershell
$REQUIRED_PLUGINS = @(
    "workflow-aggregator",  # Installs all pipeline-related plugins (including workflow-job)
    "git",                   # Git SCM support
    "blueocean"              # Blue Ocean UI for pipelines
)
```

### Modified Files

#### 1. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/3-Create-ThorgCI-Job.ps1`
- Added `$REQUIRED_PLUGINS` array as single source of truth
- Updated `Test-RequiredPlugins` function to accept and verify all plugins in array
- Updated plugin check invocation to pass plugin list to helper script

#### 2. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/impl/Install-Plugins.ps1`
- Added mandatory `$RequiredPlugins` parameter
- Removed hardcoded plugin list
- Updated installation and verification loops to use parameter

## Benefits
1. **DRY**: Single definition of required plugins
2. **KISS**: Straightforward parameter passing
3. **Maintainability**: Changes to plugin list only need to happen in one place
4. **Completeness**: Now verifies ALL plugins (including blueocean which was installed but never checked)

## Breaking Changes
`Install-Plugins.ps1` now requires `-RequiredPlugins` parameter. This is only called internally by `3-Create-ThorgCI-Job.ps1`, so no external impact.

## Testing
Infrastructure/scripting code - manual verification acceptable.
