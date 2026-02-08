# Cloudflare Tunnel Setup

Exposes local Jenkins instance to the internet via Cloudflare Tunnel, enabling remote access without port forwarding or firewall changes.

## Purpose

Provides a stable public endpoint for Jenkins running on a local machine, allowing:
- Remote build monitoring
- Webhook triggers from GitLab
- Access from any network

## Files

| File | Purpose |
|------|---------|
| `setup-tunnel.sh` | Idempotent setup and run of `jenkins-tunnel` via cloudflared |

## Prerequisites

1. **Homebrew** installed (for cloudflared installation)
2. **TMUX session** (script enforces this to prevent tunnel termination on SSH disconnect)
3. **Cloudflare account** with `thorg.app` domain configured

## Usage

```bash
# Must run inside tmux session
tmux
./setup-tunnel.sh
```

## What the Script Does (Idempotent)

The script ensures all prerequisites are met before running the tunnel:

| Step | Check | Action if Missing |
|------|-------|-------------------|
| 1 | TMUX session | Exits with error |
| 2 | cloudflared installed | `brew install cloudflared` |
| 3 | cloudflared authenticated | `cloudflared tunnel login` (browser auth) |
| 4 | Tunnel exists | `cloudflared tunnel create jenkins-tunnel` |
| 5 | Config file with ingress | Creates `~/.cloudflared/config.yml` |
| 6 | DNS route configured | `cloudflared tunnel route dns` |
| 7 | Run tunnel | `cloudflared tunnel run jenkins-tunnel` |

## Configuration

The script automatically creates `~/.cloudflared/config.yml`:

```yaml
tunnel: jenkins-tunnel
credentials-file: /path/to/.cloudflared/<UUID>.json

ingress:
  - hostname: jenkins.thorg.app
    service: http://localhost:8080
  - service: http_status:404
```

## Architecture

```
Internet Request (https://jenkins.thorg.app)
       │
       ▼
Cloudflare Edge
       │
       ▼ (Cloudflare Tunnel)
cloudflared daemon (this script)
       │
       ▼
Jenkins (localhost:8080)
```

## Why TMUX Required

The tunnel must run continuously. Running in tmux ensures:
- Tunnel survives SSH disconnections
- Can detach and reattach to monitor
- Clean shutdown via explicit termination

## Troubleshooting

### "No ingress rules were defined"
The script now handles this automatically by creating the config file with ingress rules.

### DNS not resolving
Ensure Cloudflare nameservers are set at your domain registrar (Squarespace).

### Authentication expired
Delete `~/.cloudflared/cert.pem` and re-run the script to re-authenticate.

See thorg notes: [Cloudflared Setup for Jenkins stable endpoint](thorg://notes/x2gbqphvkus6s0hevi8qsx1)
