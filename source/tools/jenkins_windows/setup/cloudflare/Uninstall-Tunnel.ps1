# Uninstall Cloudflare Tunnel for Windows Jenkins
# Cleanup script: Removes service, tunnel, and credentials
# Prerequisites: Administrator privileges

$ErrorActionPreference = "Stop"

# Get script directory and load configuration
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
. "$scriptDir\env.ps1"

function Ensure-Administrator {
    $isAdmin = ([Security.Principal.WindowsPrincipal] [Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)

    if (-not $isAdmin) {
        Write-Error "This script requires Administrator privileges. Please run from an elevated PowerShell."
        exit 1
    }
}

function Get-TunnelUuid {
    $tunnels = cloudflared tunnel list --output json 2>$null | ConvertFrom-Json

    if (-not $tunnels) {
        return $null
    }

    foreach ($tunnel in $tunnels) {
        if ($tunnel.name -eq $script:TUNNEL_NAME) {
            return $tunnel.id
        }
    }

    return $null
}

function Uninstall-WindowsService {
    Write-Host "Checking for cloudflared Windows service..."

    $service = Get-Service -Name cloudflared -ErrorAction SilentlyContinue

    if (-not $service) {
        Write-Host "✓ No cloudflared service found (already uninstalled)"
        return
    }

    Write-Host "Stopping cloudflared service..."
    Stop-Service cloudflared -Force -ErrorAction SilentlyContinue

    Write-Host "Uninstalling cloudflared service..."
    cloudflared service uninstall

    if ($LASTEXITCODE -ne 0) {
        Write-Warning "cloudflared service uninstall returned non-zero exit code, but continuing..."
    }

    # Wait for service to be removed
    Start-Sleep -Seconds 2

    # Verify service is gone
    $service = Get-Service -Name cloudflared -ErrorAction SilentlyContinue
    if ($service) {
        Write-Warning "Service still exists after uninstall, but continuing..."
    } else {
        Write-Host "✓ Service uninstalled successfully"
    }
}

function Delete-Tunnel {
    $tunnelUuid = Get-TunnelUuid

    if (-not $tunnelUuid) {
        Write-Host "✓ Tunnel [$script:TUNNEL_NAME] not found (already deleted)"
        return
    }

    Write-Host "Deleting tunnel [$script:TUNNEL_NAME] (UUID: $tunnelUuid)..."
    cloudflared tunnel delete $script:TUNNEL_NAME

    if ($LASTEXITCODE -ne 0) {
        Write-Warning "Failed to delete tunnel, but continuing with cleanup..."
    } else {
        Write-Host "✓ Tunnel deleted successfully"
    }
}

function Remove-CredentialsAndConfig {
    Write-Host "Removing credentials and config files..."

    # Remove user profile cloudflared directory
    if (Test-Path $script:CLOUDFLARED_DIR) {
        Write-Host "Removing: $script:CLOUDFLARED_DIR"
        Remove-Item -Path $script:CLOUDFLARED_DIR -Recurse -Force -ErrorAction SilentlyContinue
        Write-Host "✓ User profile cloudflared directory removed"
    } else {
        Write-Host "✓ User profile cloudflared directory not found (already removed)"
    }

    # Remove SYSTEM profile cloudflared directory
    if (Test-Path $script:SYSTEM_CLOUDFLARED_DIR) {
        Write-Host "Removing: $script:SYSTEM_CLOUDFLARED_DIR"
        Remove-Item -Path $script:SYSTEM_CLOUDFLARED_DIR -Recurse -Force -ErrorAction SilentlyContinue
        Write-Host "✓ SYSTEM profile cloudflared directory removed"
    } else {
        Write-Host "✓ SYSTEM profile cloudflared directory not found (already removed)"
    }
}

function Show-NextSteps {
    Write-Host ""
    Write-Host "================================================================================"
    Write-Host "=== Cloudflare Tunnel Cleanup Complete ==="
    Write-Host "================================================================================"
    Write-Host ""
    Write-Host "What was removed:"
    Write-Host "  - Windows service: cloudflared"
    Write-Host "  - Cloudflare tunnel: $script:TUNNEL_NAME"
    Write-Host "  - Credentials and config files"
    Write-Host ""
    Write-Host "NOTE: cloudflared binary is still installed via Chocolatey"
    Write-Host "To remove cloudflared completely:"
    Write-Host "  choco uninstall cloudflared -y"
    Write-Host ""
    Write-Host "DNS Record Cleanup (Manual):"
    Write-Host "  If you created a DNS record for $script:JENKINS_HOSTNAME,"
    Write-Host "  you should remove it from Cloudflare Dashboard:"
    Write-Host "  1. Go to: https://dash.cloudflare.com/"
    Write-Host "  2. Select domain: thorg.app"
    Write-Host "  3. Navigate to: DNS > Records"
    Write-Host "  4. Delete CNAME record: jenkins-windows"
    Write-Host ""
    Write-Host "================================================================================"
    Write-Host ""
}

function main {
    Write-Host "=== Cloudflare Tunnel Uninstall for Windows Jenkins ==="
    Write-Host ""

    Ensure-Administrator
    Uninstall-WindowsService
    Delete-Tunnel
    Remove-CredentialsAndConfig
    Show-NextSteps
}

main
