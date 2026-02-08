# PLANNER__PRIVATE.md - Implementation Plan (Private Notes)

## Analysis Notes

### Reference Implementation Analysis

The diff at `.tmp/diff-for-docker-add.txt` shows the pattern for adding cache busting to Claude Code Homebrew installation:

1. **Dockerfile Changes**: Add `ARG CLAUDE_CACHE_BUST=1` before the brew install line
2. **docker-standup.sh Changes**:
   - Add `UPDATE_CLAUDE=false` variable initialization
   - Add `-u|--update-claude` flag parsing
   - Add cache bust timestamp management logic in `build_image_if_needed()`
   - Pass `--build-arg CLAUDE_CACHE_BUST=$cache_bust_value` to docker build

### Key Differences Between Reference and Target

| Aspect | Reference | Target (devcontainer) |
|--------|-----------|----------------------|
| Stamp directory | `$HOME/.vintrin_env_var/claude_code_docker/cache_bust_timestamps/` | `$HOME/.thorg_dev_var/claude_code_docker/cache_bust_timestamps/` (as specified in requirements) |
| Script structure | Has wrapper scripts that pass args through | Single `docker-standup.sh` script |
| Build args | Uses array variable | Currently inline in docker build command |

### Target File Analysis

**Dockerfile** (`/usr/local/workplace/mirror/thorg-root-mirror-2/submodules/claude-code-docker/.devcontainer/Dockerfile`):
- Line 180: Homebrew install
- Line 183: Claude Code brew install (`RUN /home/linuxbrew/.linuxbrew/bin/brew install --cask claude-code`)
- Need to add `ARG CLAUDE_CACHE_BUST=1` between lines 180 and 182

**docker-standup.sh** (`/usr/local/workplace/mirror/thorg-root-mirror-2/submodules/claude-code-docker/.devcontainer/docker-standup.sh`):
- Line 74-81: Current `docker build` command with inline args
- Line 200-227: Current argument parsing
- Line 180-202: Main function with variable initialization
- Need to modify `build_image_if_needed()` function (lines 37-82)
- Need to add flag parsing (around line 212)
- Need to initialize `UPDATE_CLAUDE=false`

### Complexity Assessment

This is a straightforward adaptation of an existing pattern. The main considerations:
1. Ensure the timestamp directory is correct: `$HOME/.thorg_dev_var/...` (NOT `.vintrin_env_var`)
2. The target script structure is simpler (no wrapper scripts) - so no need to add argument passthrough
3. Build args should be refactored to use array for cleanliness (matching reference implementation)

### Risk Assessment

**Low Risk Items:**
- Dockerfile change is a single line addition
- Flag parsing follows existing pattern in the file

**Medium Risk Items:**
- Build args array refactor changes the flow slightly - need to test

### Questions Resolved

Q: Should the stamp directory use `.vintrin_env_var` or `.thorg_dev_var`?
A: Per requirements, use `.thorg_dev_var` to differentiate from the other docker setup.

Q: Does this script need wrapper script changes?
A: No - the devcontainer setup uses a single script, not wrapper scripts.
