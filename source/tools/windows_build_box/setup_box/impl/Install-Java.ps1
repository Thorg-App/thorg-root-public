# Install OpenJDK 21 (Adoptium Temurin) using Chocolatey and set JAVA_HOME + JAVA_21_HOME
# Idempotent: installs if missing, always ensures environment variables are set

$ErrorActionPreference = "Stop"

# Helper to refresh PATH from registry
# Note: Duplicated in each impl script per 80/20 principle (simple 4-line function)
function Refresh-Path {
    $machinePath = [System.Environment]::GetEnvironmentVariable("Path", "Machine")
    $userPath = [System.Environment]::GetEnvironmentVariable("Path", "User")
    $env:Path = "$machinePath;$userPath"
}

Write-Host "Checking for Java 21 installation..."

# Check if Java 21 is already installed
$java21AlreadyInstalled = $false
$javaInstalled = Get-Command java -ErrorAction SilentlyContinue
if ($javaInstalled) {
    # Java outputs version to stderr; use cmd /c to avoid PowerShell treating stderr as error
    $javaVersionOutput = (cmd /c "java -version 2>&1") -join "`n"
    if ($javaVersionOutput -match "version `"(\d+)") {
        $majorVersion = [int]$Matches[1]
        if ($majorVersion -eq 21) {
            Write-Host "Java 21 is already installed."
            $java21AlreadyInstalled = $true
        }
    }
}

if (-not $java21AlreadyInstalled) {
    Write-Host "Installing OpenJDK 21 (Adoptium Temurin)..."
    choco install Temurin -y

    if ($LASTEXITCODE -ne 0) {
        Write-Error "Failed to install Java 21 via Chocolatey. Exit code: $LASTEXITCODE"
        exit 1
    }
}

# Refresh PATH to pick up new installation
Refresh-Path

# Set JAVA_HOME and JAVA_21_HOME system environment variables
Write-Host "Setting JAVA_HOME and JAVA_21_HOME environment variables..."

# Find the installation path - try Get-Command first, fallback to known location
$javaCommand = Get-Command java -ErrorAction SilentlyContinue
if (-not $javaCommand) {
    Write-Host "java.exe not found in PATH, checking known installation paths..."

    # Fallback: Check common Adoptium installation paths
    $adoptiumPaths = @(
        "C:\Program Files\Eclipse Adoptium\jdk-21*\bin\java.exe",
        "C:\Program Files\Temurin\jdk-21*\bin\java.exe"
    )

    $javaExe = $null
    foreach ($pattern in $adoptiumPaths) {
        $found = Get-ChildItem -Path $pattern -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($found) {
            $javaExe = $found.FullName
            break
        }
    }

    if (-not $javaExe) {
        Write-Error "Could not find java.exe after installation. Please open a new PowerShell window and run this script again, or install Java manually."
        exit 1
    }

    $javaHome = (Get-Item $javaExe).Directory.Parent.FullName
} else {
    # java.exe is typically in jdk-21.x.x\bin\, so go up two levels to get JAVA_HOME
    $javaHome = (Get-Item $javaCommand.Source).Directory.Parent.FullName
}

# Set both JAVA_HOME and JAVA_21_HOME as Machine (system-wide) environment variables
[System.Environment]::SetEnvironmentVariable("JAVA_HOME", $javaHome, [System.EnvironmentVariableTarget]::Machine)
[System.Environment]::SetEnvironmentVariable("JAVA_21_HOME", $javaHome, [System.EnvironmentVariableTarget]::Machine)

# Also set for current session
$env:JAVA_HOME = $javaHome
$env:JAVA_21_HOME = $javaHome

Write-Host "JAVA_HOME set to: $javaHome"
Write-Host "JAVA_21_HOME set to: $javaHome"
Write-Host "Java 21 installation completed successfully."
