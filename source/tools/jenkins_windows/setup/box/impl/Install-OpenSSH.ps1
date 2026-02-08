# Install OpenSSH Server (Windows built-in feature)
# Idempotent: checks if already installed

$ErrorActionPreference = "Stop"

Write-Host "Checking for OpenSSH Server installation..."

# Check if OpenSSH Server is already installed
$sshServerCapability = Get-WindowsCapability -Online | Where-Object Name -like 'OpenSSH.Server*'

if ($sshServerCapability.State -eq "Installed") {
    Write-Host "OpenSSH Server is already installed."
} else {
    Write-Host "Installing OpenSSH Server..."
    Add-WindowsCapability -Online -Name OpenSSH.Server~~~~0.0.1.0
    # Errors will throw due to $ErrorActionPreference = "Stop"

    Write-Host "OpenSSH Server installed successfully."
}

# Start the sshd service
Write-Host "Starting sshd service..."
$service = Get-Service -Name sshd -ErrorAction SilentlyContinue

if (-not $service) {
    Write-Error "sshd service not found after installation."
    exit 1
}

if ($service.Status -ne "Running") {
    Start-Service sshd
    Write-Host "sshd service started."
} else {
    Write-Host "sshd service is already running."
}

# Set service to start automatically
Write-Host "Configuring sshd service to start automatically..."
Set-Service -Name sshd -StartupType 'Automatic'

# Verify firewall rule exists (usually created automatically)
Write-Host "Verifying firewall rule for SSH..."
$firewallRule = Get-NetFirewallRule -Name "OpenSSH-Server-In-TCP" -ErrorAction SilentlyContinue

if (-not $firewallRule) {
    Write-Host "Creating firewall rule for SSH (port 22)..."
    New-NetFirewallRule -Name 'OpenSSH-Server-In-TCP' -DisplayName 'OpenSSH Server (sshd)' -Enabled True -Direction Inbound -Protocol TCP -Action Allow -LocalPort 22
    Write-Host "Firewall rule created."
} else {
    Write-Host "Firewall rule already exists."
}

Write-Host "OpenSSH Server setup completed successfully."
