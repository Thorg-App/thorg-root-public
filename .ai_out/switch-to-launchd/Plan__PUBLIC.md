# Plan: Switch from tmux-based cloudflared to launchd service

## High-Level Approach

**Key Discovery**: Cloudflared has a built-in `cloudflared service install` command that creates and manages the launchd plist automatically. This is the recommended approach rather than creating a custom plist.

The existing script (`setup-tunnel.sh`) already handles:
- Installation of cloudflared
- Authentication (`cloudflared tunnel login`)
- Tunnel creation
- Config file generation at `~/.cloudflared/config.yml`

The script needs to be modified to:
1. Remove the tmux requirement
2. Replace the blocking `cloudflared tunnel run` with `cloudflared service install`
3. Copy config + credentials to `/etc/cloudflared/` (required for daemon mode)

## Service Choice

| Option | Command | Runs At | Config Location | Use Case |
|--------|---------|---------|-----------------|----------|
| Launch Agent | `cloudflared service install` | User login | `~/.cloudflared/` | User-specific, no sudo needed |
| **Launch Daemon** | `sudo cloudflared service install` | System boot | `/etc/cloudflared/` | System-wide, runs before login |

**Using Launch Daemon** because Jenkins needs to be accessible before anyone logs in.

## Implementation Steps

### Step 1: Modify `setup-tunnel.sh`

**File**: `source/tools/jenkins/setup/cloudflare/setup-tunnel.sh`

Changes:
1. Add `ensure_macos()` - fail early on non-macOS
2. Remove `ensure_tmux()` function and its call
3. Replace `run_tunnel()` with `install_service()`
4. Add `copy_config_to_system()` - copies config + credentials to `/etc/cloudflared/`
5. Add `uninstall_service()`, `status_service()`, `restart_service()` (simple launchctl wrappers)

### Step 2: Update thorg note

**Note**: `thorg://notes/x2gbqphvkus6s0hevi8qsx1`

Update to document:
- Removal of tmux requirement
- New subcommands: `install`, `uninstall`, `status`, `restart`
- Log location: `/Library/Logs/com.cloudflare.cloudflared.err.log`

## Script Structure

```bash
# Keep existing constants, add:
readonly SYSTEM_CLOUDFLARED_DIR="/etc/cloudflared"
readonly LAUNCHD_LABEL="com.cloudflare.cloudflared"

ensure_macos() {
  [[ "$(uname)" == "Darwin" ]] || throw "This script requires macOS (launchd)"
}

copy_config_to_system() {
  # 1. Create /etc/cloudflared/ if needed
  # 2. Copy credentials JSON file
  # 3. Generate config.yml with UPDATED credentials path pointing to /etc/cloudflared/
}

install_service() {
  # 1. Check if already installed → uninstall first for idempotency
  # 2. copy_config_to_system
  # 3. sudo cloudflared service install
  # 4. Verify running
}

uninstall_service() {
  sudo cloudflared service uninstall
}

status_service() {
  sudo launchctl list "${LAUNCHD_LABEL}" 2>/dev/null || echo "Service not installed"
}

restart_service() {
  sudo launchctl kickstart -k "system/${LAUNCHD_LABEL}"
}

main() {
  local cmd="${1:-install}"

  case "${cmd}" in
    install)
      ensure_macos
      ensure_cloudflared_installed
      ensure_cloudflared_authenticated
      ensure_tunnel_exists
      ensure_config_file
      install_service
      ;;
    uninstall)  uninstall_service ;;
    status)     status_service ;;
    restart)    restart_service ;;
    *)
      echo "Usage: $0 {install|uninstall|status|restart}"
      exit 1
      ;;
  esac
}
```

## Key Details

### Credential Path Update (Critical)
When copying to `/etc/cloudflared/`, the config.yml must reference the NEW credentials location:
```yaml
# WRONG (user path won't work for system daemon):
credentials-file: /Users/nick/.cloudflared/abc123.json

# CORRECT:
credentials-file: /etc/cloudflared/abc123.json
```

### Idempotency
`cloudflared service install` fails if plist already exists. Solution: check and uninstall first in `install_service()`.

### Preserve Existing Helpers
Keep: `echo.yellow`, `eai2`, `throw` - these are used throughout.

## Files to Modify

| File | Action |
|------|--------|
| `source/tools/jenkins/setup/cloudflare/setup-tunnel.sh` | Modify |
| Thorg note `x2gbqphvkus6s0hevi8qsx1` | Update |

## Testing

1. **Install**: `./setup-tunnel.sh install` → verify plist at `/Library/LaunchDaemons/com.cloudflare.cloudflared.plist`
2. **Status**: `./setup-tunnel.sh status` → shows running
3. **Endpoint**: `curl https://jenkins.thorg.app` → responds
4. **KeepAlive**: `sudo pkill cloudflared` → verify auto-restart
5. **Reboot**: Reboot Mac Mini → tunnel starts before login
6. **Uninstall**: `./setup-tunnel.sh uninstall` → clean removal

## Sources
- [Cloudflare docs - Run as a service on macOS](https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/do-more-with-tunnels/local-management/as-a-service/macos/)
