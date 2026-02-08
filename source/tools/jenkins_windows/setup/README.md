# Jenkins Windows Setup Process

This directory contains setup scripts organized into two phases:

## Phase 1: Box Setup (`box/`)

Prepares a clean Windows box with required dependencies.

**What it installs:**
- Git for Windows
- OpenJDK 21 (Adoptium Temurin)

**Prerequisites:**
- Administrator privileges
- Internet connection (Chocolatey will be installed automatically)

**Run:**
```powershell
cd box
.\1-Setup-Box.ps1
```

**No restart required.** You may need to open a new PowerShell window for PATH changes.

See `box/README.md` for details.

## Phase 2: Jenkins Setup (`jenkins/`)

Installs and manages Jenkins.

**What it does:**
- Downloads Jenkins LTS WAR file
- Creates Jenkins home directory

**Prerequisites:**
- Box setup completed (Java 21 installed)
- Administrator privileges

**Run:**
```powershell
cd jenkins
.\1-Install-Jenkins.ps1
.\2-Start-Jenkins.ps1
```

See `jenkins/README.md` for details.

## Design Decisions

**PARETO Principle Applied:**
- Foreground process (no Windows service) - simpler for local development
- No CASC for job creation - REST API sufficient for automated job creation
- Automated job creation via REST API - simple and maintainable
- No OpenSSH - not needed for local development (avoids restart requirement)

**Future Enhancements:**
- Jenkins CLI/REST API for automated job creation
- Windows service installation
- Configuration as Code (CASC)
- OpenSSH for remote access
