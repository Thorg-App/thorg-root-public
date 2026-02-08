# Plan Review

## Executive Summary

The implementation plan for Claude Code Homebrew cache busting is **well-structured and correctly follows the reference implementation pattern**. The plan correctly uses the required `.thorg_dev_var` directory (not `.vintrin_env_var`) and makes minimal, focused changes. One minor gap exists in help text spacing alignment, but no blocking issues were identified.

## Critical Issues (BLOCKERS)

None identified.

## Major Concerns

None identified.

## Minor Concerns

### 1. Line Number References May Drift

- **Concern**: The plan references specific line numbers (e.g., "line 202", "line 72", "line 214") which may become stale if files are edited before implementation.
- **Why**: Line numbers are fragile references; contextual anchors are more robust.
- **Suggestion**: During implementation, use the surrounding code context (which the plan already provides) rather than relying on exact line numbers. The plan's contextual examples are sufficient for correct implementation.

### 2. Help Text Formatting Alignment

- **Concern**: The plan shows aligned help options:
  ```
  -h, --help           Show this help message
  -b, --build          Force full rebuild of the Docker image
  -u, --update-claude  Rebuild only claude-code layer...
  ```
  The existing code uses simpler alignment:
  ```
  -h, --help      Show this help message
  -b, --build     Force rebuild the Docker image
  ```
- **Why**: Mixing alignment styles in the same file creates visual inconsistency.
- **Suggestion**: Either adopt the new alignment style for all options (as shown in plan) or use minimal spacing to match existing style. The plan's approach (reformatting all options) is cleaner.

## Simplification Opportunities (PARETO)

None - the plan already follows PARETO principles effectively:
- Minimal changes (~60 lines)
- Reuses proven pattern from reference implementation
- No over-engineering

## Verification Checklist

| Requirement | Plan Status |
|-------------|-------------|
| Stamp directory: `$HOME/.thorg_dev_var/claude_code_docker/cache_bust_timestamps/` | CORRECT |
| Stamp file name differentiates from other docker setup | CORRECT (`devcontainer_claude_code.stamp` vs `claude_code_docker.stamp`) |
| Same pattern as reference implementation | CORRECT |
| `-u` / `--update-claude` flag | CORRECT |
| Backward compatible (default behavior unchanged) | CORRECT |
| Atomic file writes | CORRECT |
| Build args as array | CORRECT |

## Strengths

1. **Excellent documentation**: The cache management comment block clearly explains the WHY (gotcha with post-update normal builds).

2. **Correct adaptation to target context**: The plan correctly uses devcontainer variables (`THORG_WORKSPACE_DIR`) instead of blindly copying reference variables (`SECONDARY_DOCKER_MOUNTED_DIR`).

3. **Comprehensive testing strategy**: Test cases cover all key scenarios including the critical "normal build after update" case.

4. **Atomic file writes**: Uses `mktemp` + `mv` pattern to prevent partial writes.

5. **Clear acceptance criteria**: 9 specific, verifiable criteria listed.

6. **Correct directory differentiation**: Uses `.thorg_dev_var` as required, not `.vintrin_env_var` from the reference.

## Implementation Notes

When implementing, pay attention to:

1. **Dockerfile insertion point**: Insert the `ARG CLAUDE_CACHE_BUST=1` lines between line 180 (Homebrew install RUN) and line 182 (Claude Code comment). Current file structure:
   ```dockerfile
   # line 178: # Install Homebrew (linuxbrew)
   # line 179: # Note: User handles PATH registration in their own bashrc
   # line 180: RUN NONINTERACTIVE=1 /bin/bash -c "$(curl...)"
   # --> INSERT HERE <--
   # line 182: # Install Claude Code via Homebrew...
   # line 183: RUN /home/linuxbrew/.linuxbrew/bin/brew install...
   ```

2. **docker-standup.sh build section**: The current file has the docker build at lines 74-81. Replace this entire block with the new cache management logic.

3. **Variable initialization**: Add `UPDATE_CLAUDE=false` after line 202 (after `IMAGE_NAME` initialization).

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Rationale**: The plan is sound and ready for implementation. Minor revisions relate to help text alignment consistency, which can be addressed during implementation. No blocking issues exist.
