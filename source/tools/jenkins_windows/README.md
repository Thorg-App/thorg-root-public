# Jenkins Windows Setup

This directory contains scripts and documentation for setting up Jenkins on a clean Windows box.

## Quick Start

### Prerequisites
- Windows 10/11
- Administrator privileges
- Internet connection

### Setup Steps

1. **Setup the Windows Box** (installs Git, Java 21, Node.js)
   ```powershell
   cd setup\box
   .\1-Setup-Box.ps1
   ```
   Note: You may need to open a new PowerShell window after this step for PATH changes to take effect.

2. **Install Jenkins** (downloads Jenkins WAR)
   ```powershell
   cd ..\jenkins
   .\1-Install-Jenkins.ps1
   ```

3. **Start Jenkins**
   ```powershell
   .\2-Start-Jenkins.ps1
   ```
   Jenkins will start on http://localhost:8080

4. **Create Thorg CI Job** (in another PowerShell window)
   ```powershell
   .\3-Create-ThorgCI-Job.ps1
   ```

5. **Run the Pipeline**
   - Via browser: http://localhost:8080/job/thorg-ci-windows/build
   - Via PowerShell: `Invoke-RestMethod -Uri 'http://localhost:8080/job/thorg-ci-windows/build' -Method Post`

6. **(Optional) Setup Cloudflare Tunnel** for remote access
   ```powershell
   cd ..\cloudflare
   .\1-Setup-Tunnel.ps1
   ```
   See `setup/cloudflare/README.md` for details and DNS setup instructions.

## Directory Structure

- `setup/box/` - Scripts to set up Windows box dependencies (Git, Java, Node.js)
- `setup/jenkins/` - Scripts to install and manage Jenkins
- `setup/cloudflare/` - Scripts to set up Cloudflare tunnel for remote access
- `pipeline/repo_init/` - Repository initialization scripts for Jenkins pipeline

## Management Scripts

### Jenkins (`setup/jenkins/`)

- `2-Start-Jenkins.ps1` - Start Jenkins (foreground process)
- `3-Create-ThorgCI-Job.ps1` - Create Thorg CI pipeline job via REST API
- `Stop-Jenkins.ps1` - Stop Jenkins
- `Uninstall-Jenkins.ps1` - Remove Jenkins completely

### Cloudflare Tunnel (`setup/cloudflare/`)

- `1-Setup-Tunnel.ps1` - Set up Cloudflare tunnel as Windows service
- `Uninstall-Tunnel.ps1` - Remove tunnel and service

## Configuration

Default settings (see `setup/jenkins/env.ps1`):
- Jenkins Home: `C:\Jenkins`
- Jenkins Port: `8080`
- Jenkins WAR: `C:\Jenkins\jenkins.war`

Cloudflare tunnel settings (see `setup/cloudflare/env.ps1`):
- Tunnel Name: `jenkins-windows`
- Hostname: `jenkins-windows.thorg.app`

## Pipeline

The Windows Jenkins pipeline (`/Jenkinsfile.windows`) includes:

1. **Checkout** - Checks out source code from Git
2. **Initialize Repository** - Initializes git submodules and resets workspace
3. **Hello World** - Basic test stage (placeholder for future CI stages)

Pipeline initialization is handled by `pipeline/repo_init/Initialize-Repository.ps1`.

### Automatic Builds

The job is configured with SCM polling that checks for repository changes every 5 minutes (using the schedule `H/5 * * * *`). When changes are detected on the master branch, a build is automatically triggered.

You can also trigger builds manually:
- Via browser: http://localhost:8080/job/thorg-ci-windows/build
- Via PowerShell: `Invoke-RestMethod -Uri 'http://localhost:8080/job/thorg-ci-windows/build' -Method Post`

## Cloudflare Tunnel (Remote Access)

To expose Jenkins to the internet via Cloudflare tunnel:

1. Run `setup/cloudflare/1-Setup-Tunnel.ps1`
2. Complete browser authentication with Cloudflare
3. **Set up DNS record** (manual step required):
   - Via CLI: `cloudflared tunnel route dns jenkins-windows jenkins-windows.thorg.app`
   - Or via Cloudflare Dashboard (see `setup/cloudflare/README.md`)

After setup, Jenkins will be accessible at: `https://jenkins-windows.thorg.app`

## Documentation

See the README files in each subdirectory for detailed information:
- `setup/README.md` - Setup process overview
- `setup/box/README.md` - Box setup details
- `setup/jenkins/README.md` - Jenkins setup details
- `setup/cloudflare/README.md` - Cloudflare tunnel setup and DNS instructions
- `pipeline/repo_init/README.md` - Repository initialization for pipeline
