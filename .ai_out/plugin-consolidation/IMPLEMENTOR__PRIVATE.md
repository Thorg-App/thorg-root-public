# IMPLEMENTOR PRIVATE - Plugin Consolidation

## State

Implementation COMPLETED.

## What was done

### Problem Analysis
- Found two separate plugin lists:
  - `3-Create-ThorgCI-Job.ps1`: checked for `workflow-job` and `git`
  - `Install-Plugins.ps1`: installed `workflow-aggregator`, `git`, and `blueocean`
- `workflow-aggregator` is a meta-plugin that includes `workflow-job`
- This created maintenance burden (DRY violation)

### Solution Approach
Applied KISS principle:
1. Single source of truth in orchestration script (`3-Create-ThorgCI-Job.ps1`)
2. Pass plugin list as parameter to helper script
3. Keep separation of concerns (orchestration vs installation mechanics)

### Implementation Details

#### File: 3-Create-ThorgCI-Job.ps1
1. Added `$REQUIRED_PLUGINS` array at top level (lines 13-19)
2. Updated `Test-RequiredPlugins` function to:
   - Accept `$RequiredPlugins` parameter
   - Check ALL plugins in the array (not just hardcoded workflow-job and git)
3. Updated plugin check/install invocation to pass the array

#### File: Install-Plugins.ps1
1. Added `$RequiredPlugins` as mandatory parameter
2. Removed hardcoded `$requiredPlugins` array
3. Updated installation loop to use parameter
4. Updated verification loop to check ALL plugins in parameter

## Design Decisions

### Plugin List
Kept all three plugins:
- `workflow-aggregator`: Meta-plugin that includes `workflow-job` and other pipeline plugins
- `git`: Required for SCM operations
- `blueocean`: Better UI (was being installed but never checked)

### Architecture
Kept helper script pattern instead of inlining everything because:
- Separation of concerns (orchestration vs mechanics)
- Reusability (could call Install-Plugins.ps1 separately if needed)
- Testability (each script has clear responsibility)

## Testing Notes
This is infrastructure/scripting code - manual verification acceptable per requirements.

The changes are backward compatible in behavior but break the API (Install-Plugins.ps1 now requires -RequiredPlugins parameter).
