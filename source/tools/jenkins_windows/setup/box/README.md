# Windows Box Setup for Jenkins

Sets up a Windows box with all dependencies required to run Jenkins for Thorg builds.

## What Gets Installed

This script installs:

**Via shared build box setup** (delegated to `source/tools/windows_build_box/setup_box/`):
1. **Chocolatey** - Package manager for Windows
2. **Git for Windows** - Version control
3. **OpenJDK 21 (Adoptium Temurin)** - Java runtime
4. **Node.js LTS** - JavaScript runtime

**Jenkins-specific** (installed directly):
5. **OpenSSH Server** - SSH server for remote Jenkins agent access

## Prerequisites

- Windows 10 or Windows 11
- Administrator privileges
- Internet connection

## Usage

```powershell
# Run from elevated PowerShell
.\1-Setup-Box.ps1
```

The script will:
1. Verify administrator privileges
2. Run the shared build box setup (Chocolatey, Git, Java 21, Node.js)
3. Install OpenSSH Server (if not already installed)
4. Start sshd service and set to auto-start
5. Configure firewall rule for SSH (port 22)

## After Setup

You may need to open a new PowerShell window for PATH changes to take effect.

**No restart required.**

## Scripts

- `1-Setup-Box.ps1` - Main orchestrator script (delegates to shared setup + OpenSSH)
- `impl/Install-OpenSSH.ps1` - Installs and configures OpenSSH Server (Jenkins-specific)

## Related

- **Shared build box setup**: `source/tools/windows_build_box/setup_box/` - Contains the shared scripts for installing build dependencies (Chocolatey, Git, Java, Node.js)

## Idempotency

All scripts are idempotent - safe to run multiple times. They check if software is already installed before attempting installation, making subsequent runs fast.

## Troubleshooting

**Error: "This script requires Administrator privileges"**
- Run PowerShell as Administrator (right-click > Run as Administrator)

**Error: "Shared setup script not found"**
- Ensure you are running from a complete Thorg repository checkout
- The shared setup script should be at: `source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1`

**Chocolatey installation fails**
- Verify internet connection
- Ensure TLS 1.2 is enabled: `[Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12`

**Package installation fails**
- Verify internet connection
- Try running the specific choco install command manually (e.g., `choco install git -y`)
