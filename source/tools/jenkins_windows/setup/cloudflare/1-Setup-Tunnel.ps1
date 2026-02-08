# Cloudflare Tunnel Setup for Windows Jenkins
# [Cloudflared Setup for Jenkins stable endpoint](thorg://notes/x2gbqphvkus6s0hevi8qsx1)
# Orchestrator: Sets up Cloudflare tunnel as Windows service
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

    Write-Host "Administrator privileges verified."
}

function Ensure-CloudflaredInstalled {
    # Check if cloudflared is already installed
    $cloudflaredCmd = Get-Command cloudflared -ErrorAction SilentlyContinue

    if ($cloudflaredCmd) {
        Write-Host "[OK] cloudflared is installed at [$($cloudflaredCmd.Source)]"
        return
    }

    Write-Host "--------------------------------------------------------------------------------"
    Write-Host "cloudflared is missing - installing via Chocolatey..."
    Write-Host "More info in [Cloudflared Setup for Jenkins stable endpoint](thorg://notes/x2gbqphvkus6s0hevi8qsx1)"
    Write-Host ""

    # Install cloudflared using Chocolatey
    choco install cloudflared -y

    if ($LASTEXITCODE -ne 0) {
        Write-Error "Failed to install cloudflared via Chocolatey"
        exit 1
    }

    Write-Host "[OK] cloudflared installed successfully"
    Write-Host "NOTE: You may need to open a new PowerShell window for PATH changes to take effect."
}

function Ensure-CloudflaredAuthenticated {
    $certFile = "$script:CLOUDFLARED_DIR\cert.pem"

    if (Test-Path $certFile) {
        Write-Host "[OK] cloudflared is authenticated (cert.pem exists)"
        return
    }

    Write-Host "--------------------------------------------------------------------------------"
    Write-Host "cloudflared not authenticated - logging in..."
    Write-Host "A browser window will open for authentication."
    Write-Host ""

    cloudflared tunnel login

    if ($LASTEXITCODE -ne 0) {
        Write-Error "cloudflared authentication failed"
        exit 1
    }

    if (-not (Test-Path $certFile)) {
        Write-Error "Authentication appeared to succeed but cert.pem not found at [$certFile]"
        exit 1
    }

    Write-Host "[OK] cloudflared authenticated successfully"
}

function Get-TunnelUuid {
    # Get tunnel UUID by name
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

function Ensure-TunnelExists {
    $tunnelUuid = Get-TunnelUuid

    if ($tunnelUuid) {
        Write-Host "[OK] Tunnel [$script:TUNNEL_NAME] exists with UUID=[$tunnelUuid]"
        return
    }

    Write-Host "--------------------------------------------------------------------------------"
    Write-Host "Tunnel [$script:TUNNEL_NAME] does not exist - creating..."
    Write-Host ""

    cloudflared tunnel create $script:TUNNEL_NAME

    if ($LASTEXITCODE -ne 0) {
        Write-Error "Failed to create tunnel [$script:TUNNEL_NAME]"
        exit 1
    }

    Write-Host "[OK] Tunnel created successfully"
}

function Get-CredentialsFile {
    $tunnelUuid = Get-TunnelUuid

    if (-not $tunnelUuid) {
        Write-Error "Cannot find tunnel UUID for [$script:TUNNEL_NAME]"
        exit 1
    }

    $credsFile = "$script:CLOUDFLARED_DIR\$tunnelUuid.json"

    if (-not (Test-Path $credsFile)) {
        Write-Error "Credentials file not found at [$credsFile]"
        exit 1
    }

    return $credsFile
}

function Ensure-ConfigFile {
    $credentialsFile = Get-CredentialsFile

    # Check if config file exists and has ingress rules
    if (Test-Path $script:CONFIG_FILE) {
        $configContent = Get-Content $script:CONFIG_FILE -Raw
        if ($configContent -match "(?m)^ingress:") {
            Write-Host "[OK] Config file exists with ingress rules at [$script:CONFIG_FILE]"
            return
        }
        Write-Host "Config file exists but missing ingress rules - recreating..."
    }

    Write-Host "--------------------------------------------------------------------------------"
    Write-Host "Creating config file at [$script:CONFIG_FILE]..."
    Write-Host ""

    # Ensure directory exists
    if (-not (Test-Path $script:CLOUDFLARED_DIR)) {
        New-Item -ItemType Directory -Path $script:CLOUDFLARED_DIR -Force | Out-Null
    }

    # Create config file
    $configContent = @"
tunnel: $script:TUNNEL_NAME
credentials-file: $credentialsFile

ingress:
  - hostname: $script:JENKINS_HOSTNAME
    service: http://localhost:$script:JENKINS_PORT
  - service: http_status:404
"@

    Set-Content -Path $script:CONFIG_FILE -Value $configContent -Encoding UTF8

    Write-Host "[OK] Config file created:"
    Write-Host ""
    Get-Content $script:CONFIG_FILE | ForEach-Object { Write-Host "  $_" }
    Write-Host ""
}

function Copy-CredentialsToSystemProfile {
    Write-Host "--------------------------------------------------------------------------------"
    Write-Host "Copying credentials to SYSTEM user profile..."
    Write-Host "WHY: Windows service runs as SYSTEM user and needs access to credentials"
    Write-Host ""

    # Ensure system cloudflared directory exists
    if (-not (Test-Path $script:SYSTEM_CLOUDFLARED_DIR)) {
        New-Item -ItemType Directory -Path $script:SYSTEM_CLOUDFLARED_DIR -Force | Out-Null
        Write-Host "Created directory: $script:SYSTEM_CLOUDFLARED_DIR"
    }

    # Copy cert.pem
    $certSource = "$script:CLOUDFLARED_DIR\cert.pem"
    $certDest = "$script:SYSTEM_CLOUDFLARED_DIR\cert.pem"
    Copy-Item -Path $certSource -Destination $certDest -Force
    Write-Host "Copied: cert.pem"

    # Copy credentials file
    $credsFile = Get-CredentialsFile
    $tunnelUuid = Get-TunnelUuid
    $credsDest = "$script:SYSTEM_CLOUDFLARED_DIR\$tunnelUuid.json"
    Copy-Item -Path $credsFile -Destination $credsDest -Force
    Write-Host "Copied: $tunnelUuid.json"

    # Create config file with SYSTEM profile paths (not user profile paths)
    # WHY: Service runs as SYSTEM and needs paths it can access
    $configDest = "$script:SYSTEM_CLOUDFLARED_DIR\config.yml"
    $systemConfigContent = @"
tunnel: $script:TUNNEL_NAME
credentials-file: $credsDest

ingress:
  - hostname: $script:JENKINS_HOSTNAME
    service: http://localhost:$script:JENKINS_PORT
  - service: http_status:404
"@
    Set-Content -Path $configDest -Value $systemConfigContent -Encoding UTF8
    Write-Host "Created: config.yml (with SYSTEM profile paths)"
    Write-Host ""

    # Verify files exist
    if (-not (Test-Path $certDest)) {
        Write-Error "Verification failed: cert.pem not found at [$certDest]"
        exit 1
    }
    if (-not (Test-Path $credsDest)) {
        Write-Error "Verification failed: credentials not found at [$credsDest]"
        exit 1
    }
    if (-not (Test-Path $configDest)) {
        Write-Error "Verification failed: config.yml not found at [$configDest]"
        exit 1
    }

    Write-Host "[OK] All files verified at SYSTEM profile location"
}

function Install-AsWindowsService {
    Write-Host "--------------------------------------------------------------------------------"
    Write-Host "Installing cloudflared as Windows service..."
    Write-Host ""

    # Check if service already exists
    $service = Get-Service -Name cloudflared -ErrorAction SilentlyContinue

    if ($service) {
        Write-Host "Service already exists. Uninstalling and reinstalling..."
        cloudflared service uninstall
        Start-Sleep -Seconds 2
    }

    # Install service (creates base service registration)
    cloudflared service install

    if ($LASTEXITCODE -ne 0) {
        Write-Error "Failed to install cloudflared as Windows service"
        exit 1
    }

    Write-Host "[OK] Service installed successfully"
    Write-Host ""

    # Configure service to use SYSTEM profile config
    # WHY: cloudflared service install doesn't accept --config flag,
    #      and the default binary path doesn't include config location.
    #      Service runs as SYSTEM and needs explicit config path.
    $cloudflaredExe = (Get-Command cloudflared).Source
    $configPath = "$script:SYSTEM_CLOUDFLARED_DIR\config.yml"
    $binPath = "`"$cloudflaredExe`" --config `"$configPath`" tunnel run"

    Write-Host "Configuring service binary path..."
    Write-Host "  Binary: $cloudflaredExe"
    Write-Host "  Config: $configPath"

    # Note: sc.exe requires space after 'binPath='
    sc.exe config cloudflared binPath= $binPath

    if ($LASTEXITCODE -ne 0) {
        Write-Error "Failed to configure cloudflared service binary path"
        exit 1
    }

    Write-Host "[OK] Service configured"
    Write-Host ""

    # Start service
    Write-Host "Starting cloudflared service..."
    Start-Service cloudflared

    # Poll for service to start (up to 10 seconds)
    $maxAttempts = 10
    $attempt = 0
    $service = Get-Service -Name cloudflared

    while ($service.Status -ne 'Running' -and $attempt -lt $maxAttempts) {
        Start-Sleep -Seconds 1
        $attempt++
        $service = Get-Service -Name cloudflared
        Write-Host "  Waiting for service to start... (attempt $attempt/$maxAttempts, status: $($service.Status))"
    }

    # Verify service is running
    if ($service.Status -ne 'Running') {
        Write-Host ""
        Write-Host "[ERROR] Service failed to start. Diagnostics:"
        Write-Host "  Service status: $($service.Status)"
        Write-Host ""
        Write-Host "  Config file at SYSTEM profile:"
        Get-Content "$script:SYSTEM_CLOUDFLARED_DIR\config.yml" | ForEach-Object { Write-Host "    $_" }
        Write-Host ""
        Write-Host "  Check Windows Event Viewer for cloudflared errors:"
        Write-Host "    Event Viewer > Windows Logs > Application"
        Write-Host ""
        Write-Host "  Try manual start for more details:"
        Write-Host "    cloudflared --config `"$script:SYSTEM_CLOUDFLARED_DIR\config.yml`" tunnel run"
        Write-Host ""
        Write-Error "Service installed but not running. Status: $($service.Status)"
        exit 1
    }

    Write-Host "[OK] Service is running"
}

function Show-DnsSetupInstructions {
    $tunnelUuid = Get-TunnelUuid

    Write-Host ""
    Write-Host "================================================================================"
    Write-Host "=== Cloudflare Tunnel Setup Complete ==="
    Write-Host "================================================================================"
    Write-Host ""
    Write-Host "Tunnel Name: $script:TUNNEL_NAME"
    Write-Host "Tunnel UUID: $tunnelUuid"
    Write-Host "Hostname: $script:JENKINS_HOSTNAME"
    Write-Host ""
    Write-Host "IMPORTANT: DNS Setup Required"
    Write-Host "----------------------------"
    Write-Host ""
    Write-Host "Option 1: Via cloudflared CLI (try this first):"
    Write-Host "  cloudflared tunnel route dns $script:TUNNEL_NAME $script:JENKINS_HOSTNAME"
    Write-Host ""
    Write-Host "Option 2: Via Cloudflare Dashboard (if CLI fails):"
    Write-Host "  1. Go to: https://dash.cloudflare.com/"
    Write-Host "  2. Select domain: thorg.app"
    Write-Host "  3. Navigate to: DNS > Records"
    Write-Host "  4. Add CNAME record:"
    Write-Host "     - Name: jenkins-windows"
    Write-Host "     - Target: $tunnelUuid.cfargotunnel.com"
    Write-Host "     - Proxy status: Proxied (orange cloud ON)"
    Write-Host ""
    Write-Host "After DNS setup, Jenkins will be accessible at:"
    Write-Host "  https://$script:JENKINS_HOSTNAME"
    Write-Host ""
    Write-Host "Service Management:"
    Write-Host "  View status:  Get-Service cloudflared"
    Write-Host "  Stop service: Stop-Service cloudflared"
    Write-Host "  Start service: Start-Service cloudflared"
    Write-Host ""
    Write-Host "For more details, see README.md in this directory."
    Write-Host "================================================================================"
    Write-Host ""
}

function main {
    Write-Host "=== Cloudflare Tunnel Setup for Windows Jenkins ==="
    Write-Host ""

    Ensure-Administrator
    Ensure-CloudflaredInstalled
    Ensure-CloudflaredAuthenticated
    Ensure-TunnelExists
    Ensure-ConfigFile
    Copy-CredentialsToSystemProfile
    Install-AsWindowsService
    Show-DnsSetupInstructions
}

main
