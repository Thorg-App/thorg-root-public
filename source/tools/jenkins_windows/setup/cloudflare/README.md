# Cloudflare Tunnel Setup for Windows Jenkins

This directory contains scripts to set up a Cloudflare tunnel for Windows Jenkins, enabling secure external access to Jenkins without exposing ports directly.

## Overview

The tunnel configuration:
- **Tunnel Name**: `jenkins-windows`
- **Hostname**: `jenkins-windows.thorg.app`
- **Local Service**: `http://localhost:8080` (Jenkins)
- **Service Type**: Windows service (runs as SYSTEM user)

## Prerequisites

1. **Administrator privileges** - Required for service installation
2. **Chocolatey installed** - For cloudflared installation (will be installed automatically if missing)
3. **Jenkins running** - On port 8080 (default)
4. **Cloudflare account access** - For authentication and DNS setup

## Quick Start

### 1. Run Setup Script

Open PowerShell as Administrator and run:

```powershell
cd source\tools\jenkins_windows\setup\cloudflare
.\1-Setup-Tunnel.ps1
```

The script will:
1. Install `cloudflared` via Chocolatey (if not already installed)
2. Authenticate with Cloudflare (browser window will open)
3. Create tunnel `jenkins-windows`
4. Generate configuration files
5. Copy credentials to SYSTEM user profile
6. Install and start Windows service
7. Display DNS setup instructions

### 2. Setup DNS Record

After running the setup script, you must configure DNS. Choose one option:

#### Option A: Via cloudflared CLI (Recommended)

```powershell
cloudflared tunnel route dns jenkins-windows jenkins-windows.thorg.app
```

#### Option B: Via Cloudflare Dashboard

1. Go to [Cloudflare Dashboard](https://dash.cloudflare.com/)
2. Select domain: **thorg.app**
3. Navigate to: **DNS > Records**
4. Click **Add record**
5. Configure:
   - **Type**: CNAME
   - **Name**: jenkins-windows
   - **Target**: `<tunnel-uuid>.cfargotunnel.com` (see setup script output for UUID)
   - **Proxy status**: Proxied (orange cloud **ON**)
6. Click **Save**

### 3. Verify Setup

1. Check service status:
   ```powershell
   Get-Service cloudflared
   ```

2. Access Jenkins:
   - Navigate to: `https://jenkins-windows.thorg.app`
   - Should redirect to your Jenkins instance

## File Structure

```
cloudflare/
├── README.md                 # This file
├── env.ps1                   # Configuration variables
├── 1-Setup-Tunnel.ps1        # Main setup script
└── Uninstall-Tunnel.ps1      # Cleanup script
```

## Configuration

All configuration is in `env.ps1`:

```powershell
$script:TUNNEL_NAME = "jenkins-windows"
$script:JENKINS_HOSTNAME = "jenkins-windows.thorg.app"
$script:JENKINS_PORT = 8080
$script:CLOUDFLARED_DIR = "$env:USERPROFILE\.cloudflared"
$script:CONFIG_FILE = "$script:CLOUDFLARED_DIR\config.yml"
$script:SYSTEM_CLOUDFLARED_DIR = "C:\Windows\System32\config\systemprofile\.cloudflared"
```

### Config File Location

The tunnel configuration is stored at:
- **User profile**: `%USERPROFILE%\.cloudflared\config.yml`
- **SYSTEM profile**: `C:\Windows\System32\config\systemprofile\.cloudflared\config.yml`

WHY: The service runs as SYSTEM user, so credentials must be copied to the system profile directory.

### Generated config.yml

```yaml
tunnel: jenkins-windows
credentials-file: C:\Users\<username>\.cloudflared\<tunnel-uuid>.json

ingress:
  - hostname: jenkins-windows.thorg.app
    service: http://localhost:8080
  - service: http_status:404
```

## Service Management

### View Status
```powershell
Get-Service cloudflared
```

### Stop Service
```powershell
Stop-Service cloudflared
```

### Start Service
```powershell
Start-Service cloudflared
```

### Restart Service
```powershell
Restart-Service cloudflared
```

### View Service Logs
```powershell
# Check Event Viewer > Windows Logs > Application
# Filter by Source: cloudflared
```

## Troubleshooting

### Service won't start

1. Check if credentials exist in SYSTEM profile:
   ```powershell
   Test-Path C:\Windows\System32\config\systemprofile\.cloudflared\cert.pem
   Test-Path C:\Windows\System32\config\systemprofile\.cloudflared\<tunnel-uuid>.json
   Test-Path C:\Windows\System32\config\systemprofile\.cloudflared\config.yml
   ```

2. If files are missing, run setup script again:
   ```powershell
   .\1-Setup-Tunnel.ps1
   ```

### Tunnel not accessible from internet

1. Verify DNS record is configured (see "Setup DNS Record" above)
2. Check tunnel status:
   ```powershell
   cloudflared tunnel info jenkins-windows
   ```
3. Verify service is running:
   ```powershell
   Get-Service cloudflared
   ```

### Authentication issues

If you need to re-authenticate:
```powershell
cloudflared tunnel login
```

Then run setup script again to update credentials.

### Multiple tunnels

If you need to manage multiple tunnels, you can list all tunnels:
```powershell
cloudflared tunnel list
```

## Uninstallation

To completely remove the tunnel setup:

```powershell
.\Uninstall-Tunnel.ps1
```

This will:
1. Stop and uninstall the Windows service
2. Delete the tunnel from Cloudflare
3. Remove all credentials and config files

**Note**: You must manually remove the DNS record from Cloudflare Dashboard.

To also remove cloudflared binary:
```powershell
choco uninstall cloudflared -y
```

## Comparison with Mac Setup

| Aspect | Mac | Windows |
|--------|-----|---------|
| Tunnel Name | `jenkins-tunnel` | `jenkins-windows` |
| Hostname | `jenkins.thorg.app` | `jenkins-windows.thorg.app` |
| Installation | `brew install cloudflared` | `choco install cloudflared` |
| Service Type | Runs in tmux | Windows service (SYSTEM user) |
| Config Location | `~/.cloudflared/` | `%USERPROFILE%\.cloudflared\` + SYSTEM profile |
| Script Pattern | Single bash file with functions | Single PowerShell file with functions |

## Reference Links

- [Cloudflare Tunnel Documentation](https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/)
- [Run as Windows Service](https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/downloads/run-tunnel-as-windows-service/)
- [Cloudflared Setup for Jenkins (Thorg Notes)](thorg://notes/x2gbqphvkus6s0hevi8qsx1)
- Mac setup script: `/source/tools/jenkins/setup/cloudflare/setup-tunnel.sh`

## Support

For issues or questions:
1. Check troubleshooting section above
2. Review Cloudflare tunnel documentation
3. Check Windows Event Viewer for service logs
4. Verify all prerequisites are met
