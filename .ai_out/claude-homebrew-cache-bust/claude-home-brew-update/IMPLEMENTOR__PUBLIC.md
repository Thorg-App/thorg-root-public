# Implementation Complete: Claude Code Homebrew Cache Busting

## Summary

Successfully implemented cache busting for Claude Code Homebrew installation in the devcontainer Docker setup. This allows users to force a rebuild of just the Claude Code layer without rebuilding the entire Docker image.

## Files Modified

### 1. `/submodules/claude-code-docker/.devcontainer/Dockerfile`

**Change**: Added `ARG CLAUDE_CACHE_BUST=1` before the Claude Code brew install line.

```dockerfile
# Cache-bust arg for claude-code updates (use --update-claude flag in docker-standup.sh to bust)
ARG CLAUDE_CACHE_BUST=1
# Install Claude Code via Homebrew (using direct path since PATH not yet configured)
RUN /home/linuxbrew/.linuxbrew/bin/brew install --cask claude-code
```

**Location**: Lines 182-185 (after Homebrew install, before Claude Code install)

### 2. `/submodules/claude-code-docker/.devcontainer/docker-standup.sh`

**Changes**:

1. **Variable Initialization** (line 203):
   - Added `UPDATE_CLAUDE=false` in the Configuration section

2. **Flag Parsing** (lines 217-221):
   - Added `-u|--update-claude` case handling that sets `UPDATE_CLAUDE=true`

3. **Help Text** (lines 158-163):
   - Updated `show_usage()` with properly aligned options
   - Added documentation for `-u, --update-claude` flag
   - Updated `-b, --build` description to "Force full rebuild"

4. **Cache Bust Logic** (lines 74-137):
   - Added UPDATE_CLAUDE check before build section
   - Added comprehensive comment block explaining the cache management "gotcha"
   - Implemented persistent timestamp file management at `$HOME/.thorg_dev_var/claude_code_docker/cache_bust_timestamps/devcontainer_claude_code.stamp`
   - Used atomic file writes (mktemp + mv) for safety
   - Refactored build args to array format

## Usage

```bash
# Normal build (uses cached Claude Code layer)
./docker-standup.sh

# Force rebuild of only Claude Code layer
./docker-standup.sh -u
./docker-standup.sh --update-claude

# Force full rebuild (all layers)
./docker-standup.sh -b
./docker-standup.sh --build
```

## Deviations from Plan

None. Implementation follows the approved plan exactly.

## Key Implementation Details

### Stamp Directory
- Location: `$HOME/.thorg_dev_var/claude_code_docker/cache_bust_timestamps/`
- File: `devcontainer_claude_code.stamp`
- Differentiates from the reference implementation which uses `.vintrin_env_var`

### Cache Management Explanation
The comment block in the code explains why a persistent timestamp is necessary:
- After a `--update-claude` build (timestamp X), a normal build must use X
- Otherwise, it would use the default value (1), which differs from X
- This would cause an unwanted rebuild every time after using `--update-claude`

## Acceptance Criteria Status

1. [x] `ARG CLAUDE_CACHE_BUST=1` present in Dockerfile before brew install line
2. [x] `--update-claude` / `-u` flag accepted by docker-standup.sh
3. [x] Timestamp stored in `$HOME/.thorg_dev_var/claude_code_docker/cache_bust_timestamps/devcontainer_claude_code.stamp`
4. [x] First build generates and persists timestamp
5. [x] Normal builds reuse existing timestamp
6. [x] `--update-claude` generates new timestamp
7. [x] Post-update normal builds use the new timestamp (not default)
8. [x] Help output documents the new flag
9. [x] All existing functionality continues to work (no breaking changes)
