# Implementation Plan: Claude Code Homebrew Cache Busting for Devcontainer

## Problem Understanding

### Goal
Add a cache busting mechanism for the Claude Code Homebrew installation in the devcontainer Docker setup. This allows users to force a rebuild of just the Claude Code layer without rebuilding the entire Docker image.

### Key Requirements
1. Add `ARG CLAUDE_CACHE_BUST=1` before the brew install line in Dockerfile
2. Add `--update-claude` / `-u` flag to `docker-standup.sh`
3. Use stamp directory: `$HOME/.thorg_dev_var/claude_code_docker/cache_bust_timestamps/`
4. Follow the reference implementation pattern from `.tmp/diff-for-docker-add.txt`

### Constraints
- Must maintain backward compatibility (default behavior unchanged)
- Must use persistent timestamp file for cache consistency
- Must differentiate from other docker setups by using `.thorg_dev_var` (NOT `.vintrin_env_var`)

---

## High-Level Architecture

### How Cache Busting Works

```
Normal Build:                        With --update-claude:
+------------------+                 +------------------+
| Dockerfile       |                 | Dockerfile       |
| ARG CLAUDE_CACHE |                 | ARG CLAUDE_CACHE |
|   = <timestamp>  | (same value)    |   = <new_timestamp>| (new value)
+------------------+                 +------------------+
        |                                    |
        v                                    v
  [Cache HIT]                          [Cache MISS]
  Use cached layer                     Rebuild layer
```

### Persistent Timestamp Strategy

The timestamp must be stored persistently because:
- After a `--update-claude` build (timestamp X), a normal build must use X (not default 1)
- Otherwise, the cache key would differ and cause unwanted rebuilds

---

## Implementation Phases

### Phase 1: Modify Dockerfile

**Goal**: Add cache bust ARG before the Claude Code installation

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/submodules/claude-code-docker/.devcontainer/Dockerfile`

**Changes**:

Insert the following lines between the Homebrew install comment (line 178) and the Claude Code install (line 182-183):

```dockerfile
# Cache-bust arg for claude-code updates (use --update-claude flag in docker-standup.sh to bust)
ARG CLAUDE_CACHE_BUST=1
```

**Location**: After line 180 (the Homebrew install RUN command), before line 182 (the Claude Code install comment).

**Resulting Section** (lines 178-185):
```dockerfile
# Install Homebrew (linuxbrew)
# Note: User handles PATH registration in their own bashrc
RUN NONINTERACTIVE=1 /bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"

# Cache-bust arg for claude-code updates (use --update-claude flag in docker-standup.sh to bust)
ARG CLAUDE_CACHE_BUST=1
# Install Claude Code via Homebrew (using direct path since PATH not yet configured)
RUN /home/linuxbrew/.linuxbrew/bin/brew install --cask claude-code
```

**Verification**: Dockerfile syntax validation via `docker build --check` or visual inspection.

---

### Phase 2: Modify docker-standup.sh - Variable Initialization

**Goal**: Initialize the `UPDATE_CLAUDE` flag variable

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/submodules/claude-code-docker/.devcontainer/docker-standup.sh`

**Changes**:

Add after line 202 (after `IMAGE_NAME` initialization):

```bash
  UPDATE_CLAUDE=false
```

**Resulting Section** (lines 200-204):
```bash
  # Configuration
  CONTAINER_NAME="dev-container-$(basename "${WORKSPACE_DIR:?}")-$(date +%s)"
  IMAGE_NAME="devcontainer-snapshot:latest"
  UPDATE_CLAUDE=false
```

---

### Phase 3: Modify docker-standup.sh - Flag Parsing

**Goal**: Add command-line flag parsing for `--update-claude` / `-u`

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/submodules/claude-code-docker/.devcontainer/docker-standup.sh`

**Changes**:

After the `-b|--build)` case block (around line 214-216), add:

```bash
          -u|--update-claude)
              echo "Will rebuild claude-code layer (using cached layers above)..."
              UPDATE_CLAUDE=true
              shift
              ;;
```

**Resulting Section** (lines 212-226):
```bash
          -b|--build)
              echo "Forcing full image rebuild..."
              docker rmi "$IMAGE_NAME" 2>/dev/null || true
              shift
              ;;
          -u|--update-claude)
              echo "Will rebuild claude-code layer (using cached layers above)..."
              UPDATE_CLAUDE=true
              shift
              ;;
          -n|--name)
              CONTAINER_NAME="$2"
              shift 2
              ;;
```

---

### Phase 4: Modify docker-standup.sh - Update show_usage()

**Goal**: Document the new flag in help output

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/submodules/claude-code-docker/.devcontainer/docker-standup.sh`

**Changes**:

Update the `show_usage()` function (around lines 154-178) to include the new flag:

Replace lines 158-161:
```bash
Options:
    -h, --help      Show this help message
    -b, --build     Force rebuild the Docker image
    -n, --name      Set custom container name (default: dev-container-TIMESTAMP)
```

With:
```bash
Options:
    -h, --help           Show this help message
    -b, --build          Force full rebuild of the Docker image
    -u, --update-claude  Rebuild only claude-code layer (uses cached layers above)
                         Cache state: ~/.thorg_dev_var/claude_code_docker/cache_bust_timestamps/
    -n, --name           Set custom container name (default: dev-container-TIMESTAMP)
```

---

### Phase 5: Modify docker-standup.sh - Cache Bust Logic in build_image_if_needed()

**Goal**: Implement the cache bust timestamp management and pass build arg

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/submodules/claude-code-docker/.devcontainer/docker-standup.sh`

**Changes**:

#### 5a. Add UPDATE_CLAUDE check after the existing rebuild checks

After line 72 (end of entry_point check), add:

```bash
    # Force rebuild if --update-claude flag was passed
    if [[ "${UPDATE_CLAUDE:-false}" == true ]]; then
        echo "UPDATE_CLAUDE flag set - forcing rebuild of claude-code layer..."
        should_rebuild=true
    fi
```

#### 5b. Replace the docker build section

Replace lines 74-81:
```bash
    if [[ "$should_rebuild" == true ]]; then
        eai2 docker build \
            --build-arg PATH_TO_USER_ENVIRONMENT="$PATH_TO_USER_ENVIRONMENT" \
            --build-arg THORG_WORKSPACE_DIR="$THORG_WORKSPACE_DIR" \
            --build-arg TZ="$(gnu_date +%Z)" \
            -t "$IMAGE_NAME" \
            .
    fi
```

With:
```bash
    if [[ "$should_rebuild" == true ]]; then
        # ============================================================================
        # Claude Code Layer Cache Management
        # ============================================================================
        # Problem: Docker layer caching for the claude-code install layer.
        #   - We want normal builds to use the cached layer (fast).
        #   - We want `--update-claude` to bust ONLY that layer (rebuild claude-code).
        #
        # Solution: Use a persistent timestamp file as the cache key.
        #   - The CLAUDE_CACHE_BUST build arg controls the layer's cache key.
        #   - We store the timestamp in a file so it stays consistent across builds.
        #   - Normal builds: read existing timestamp → same value → cache hit.
        #   - With --update-claude: generate new timestamp → different value → cache miss.
        #
        # Why not just pass timestamp on --update-claude only?
        #   - Gotcha: After a --update-claude build (timestamp X), a normal build
        #     would use default value (1), which differs from X, causing unwanted rebuild.
        #   - By always using the file value, we maintain consistency.
        # ============================================================================
        local stamp_dir="$HOME/.thorg_dev_var/claude_code_docker/cache_bust_timestamps"
        local stamp_file="$stamp_dir/devcontainer_claude_code.stamp"
        local cache_bust_value=""

        # Read existing timestamp if available
        if [[ -f "$stamp_file" ]] && [[ -s "$stamp_file" ]]; then
            cache_bust_value="$(cat "$stamp_file")"
        fi

        # Generate new timestamp if: UPDATE_CLAUDE flag set OR no existing timestamp (first build)
        if [[ "${UPDATE_CLAUDE:-false}" == true ]] || [[ -z "$cache_bust_value" ]]; then
            cache_bust_value="$(gnu_date +%s)"
            mkdir -p "$stamp_dir"
            # Atomic write: write to temp file, then move (avoids partial writes on interrupt)
            local temp_file
            temp_file="$(mktemp "${stamp_dir}/tmp.XXXXXX")"
            echo "$cache_bust_value" > "$temp_file"
            mv "$temp_file" "$stamp_file"
            if [[ "${UPDATE_CLAUDE:-false}" == true ]]; then
                echo "UPDATE_CLAUDE: Generated new cache-bust timestamp=[$cache_bust_value]"
            else
                echo "First build: Generated initial cache-bust timestamp=[$cache_bust_value]"
            fi
        else
            echo "Using existing cache-bust timestamp=[$cache_bust_value]"
        fi

        local build_args=(
            --build-arg PATH_TO_USER_ENVIRONMENT="$PATH_TO_USER_ENVIRONMENT"
            --build-arg THORG_WORKSPACE_DIR="$THORG_WORKSPACE_DIR"
            --build-arg TZ="$(gnu_date +%Z)"
            --build-arg "CLAUDE_CACHE_BUST=$cache_bust_value"
        )

        eai2 docker build \
            "${build_args[@]}" \
            -t "$IMAGE_NAME" \
            .
    fi
```

---

## Technical Considerations

### Timestamp File Naming
- Using `devcontainer_claude_code.stamp` instead of `claude_code_docker.stamp` to differentiate from the other docker setup that uses `.vintrin_env_var`

### Atomic File Writes
The implementation uses `mktemp` + `mv` pattern for atomic writes to prevent:
- Partial writes on interrupt
- Race conditions in concurrent scenarios

### Build Args Array
Refactoring to use array for build args improves:
- Readability
- Maintainability when adding new args
- Consistency with reference implementation

---

## Testing Strategy

### Test Case 1: First Build (No Timestamp File)
1. Ensure no stamp file exists: `rm -f ~/.thorg_dev_var/claude_code_docker/cache_bust_timestamps/devcontainer_claude_code.stamp`
2. Run: `./docker-standup.sh`
3. **Expected**:
   - Message: "First build: Generated initial cache-bust timestamp=[...]"
   - Stamp file created with timestamp
   - Full build completes

### Test Case 2: Normal Rebuild (Existing Timestamp)
1. Ensure stamp file exists from Test Case 1
2. Run: `./docker-standup.sh -b`
3. **Expected**:
   - Message: "Using existing cache-bust timestamp=[...]"
   - Same timestamp value as Test Case 1
   - Claude Code layer uses cache (if not other changes)

### Test Case 3: Update Claude Flag
1. Note current timestamp value: `cat ~/.thorg_dev_var/claude_code_docker/cache_bust_timestamps/devcontainer_claude_code.stamp`
2. Run: `./docker-standup.sh -u`
3. **Expected**:
   - Message: "Will rebuild claude-code layer..."
   - Message: "UPDATE_CLAUDE: Generated new cache-bust timestamp=[...]"
   - New timestamp differs from old
   - Claude Code layer rebuilds
   - Layers above Claude Code use cache

### Test Case 4: Normal Build After Update
1. After Test Case 3, run: `./docker-standup.sh -b`
2. **Expected**:
   - Message: "Using existing cache-bust timestamp=[...]"
   - Timestamp matches the one from Test Case 3 (NOT default 1)
   - Claude Code layer uses cache

### Test Case 5: Help Flag
1. Run: `./docker-standup.sh -h`
2. **Expected**: Help output includes `-u, --update-claude` documentation

---

## Acceptance Criteria

1. [ ] `ARG CLAUDE_CACHE_BUST=1` present in Dockerfile before brew install line
2. [ ] `--update-claude` / `-u` flag accepted by docker-standup.sh
3. [ ] Timestamp stored in `$HOME/.thorg_dev_var/claude_code_docker/cache_bust_timestamps/devcontainer_claude_code.stamp`
4. [ ] First build generates and persists timestamp
5. [ ] Normal builds reuse existing timestamp
6. [ ] `--update-claude` generates new timestamp
7. [ ] Post-update normal builds use the new timestamp (not default)
8. [ ] Help output documents the new flag
9. [ ] All existing functionality continues to work

---

## Files Modified Summary

| File | Type of Change |
|------|----------------|
| `.devcontainer/Dockerfile` | Add `ARG CLAUDE_CACHE_BUST=1` (2 lines) |
| `.devcontainer/docker-standup.sh` | Add flag parsing, cache logic, help text (~60 lines) |
