# Jenkins Setup

Scripts to install, run, and manage Jenkins on Windows.

## Prerequisites

- Box setup completed (`setup/box/1-Setup-Box.ps1`)
- Java 21 installed
- Administrator privileges

## Installation

```powershell
.\1-Install-Jenkins.ps1
```

This will:
- Download Jenkins LTS WAR file to `C:\Jenkins\jenkins.war`
- Create Jenkins home directory at `C:\Jenkins`

## Starting Jenkins

```powershell
.\2-Start-Jenkins.ps1
```

Jenkins will:
- Start on http://localhost:8080
- Run as a background process
- Skip the initial setup wizard (`-Djenkins.install.runSetupWizard=false`)
- Enable security with username `admin` and secure random password

**Authentication:**
- Username: `admin`
- Password: Secure random password generated during installation
- Stored at: `C:\Jenkins\secrets\admin-password.txt`
- Password is **automatically pushed** to git repository for Unix access

## Creating the Thorg CI Windows Job

In another PowerShell window (while Jenkins is running):
```powershell
.\3-Create-ThorgCI-Job.ps1
```

This creates a pipeline job via REST API that uses Git SCM to checkout the repository and run the pipeline defined in `Jenkinsfile.windows`.

**Automatic Builds (SCM Polling):**
- Job polls the repository every 5 minutes for changes
- Automatically triggers a build when changes are detected on the `master` branch
- Uses Jenkins hash-based scheduling (`H/5 * * * *`) to spread load

**Manual trigger:**
- Via browser: http://localhost:8080/job/thorg-ci-windows/build (login required)
- The job creation script handles authentication automatically

## Stopping Jenkins

```powershell
.\Stop-Jenkins.ps1
```

## Uninstalling Jenkins

```powershell
.\Uninstall-Jenkins.ps1
```

This will:
- Stop Jenkins if running
- Delete the entire `C:\Jenkins` directory

## Configuration

See `env.ps1` for configuration variables:
- `JENKINS_HOME` - Jenkins home directory (default: `C:\Jenkins`)
- `JENKINS_PORT` - HTTP port (default: `8080`)
- `JENKINS_WAR` - Path to Jenkins WAR file

To change configuration, edit `env.ps1` before running installation.

## Scripts

- `env.ps1` - Configuration variables
- `1-Install-Jenkins.ps1` - Download and install Jenkins
- `2-Start-Jenkins.ps1` - Start Jenkins server
- `3-Create-ThorgCI-Job.ps1` - Install plugins and create Thorg CI pipeline job via REST API
- `Stop-Jenkins.ps1` - Stop Jenkins server
- `Uninstall-Jenkins.ps1` - Remove Jenkins completely
- `impl/Download-Jenkins.ps1` - Downloads Jenkins WAR file
- `impl/Install-Plugins.ps1` - Installs required pipeline and Git plugins
- `impl/Push-WindowsPassword.ps1` - Pushes password to git repository for Unix access
- `init.groovy.d/enable-security-windows.groovy` - Enables authentication with generated password

## Accessing from Unix Dev Machine

Password is automatically pushed to git when Jenkins starts. From Unix:

```bash
# Get the stored password
jenkins.windows.get_password

# Get the endpoint URL
jenkins.windows.get_endpoint

# Open Jenkins in browser with credentials displayed
jenkins.windows.open_in_web_browser
```

## Design Decisions

**True Background Process (not Windows Service):**
- Uses `-WindowStyle Hidden` to create a detached process that persists after terminal closes
- Logging via Jenkins `--logfile` parameter (required since `-WindowStyle` cannot use output redirection)
- Use `Stop-Jenkins.ps1` or Task Manager to stop
- Simpler than Windows Service for local development

**Security Enabled with Random Password:**
- Password generated during installation (`1-Install-Jenkins.ps1`)
- Stored at `C:\Jenkins\secrets\admin-password.txt`
- Groovy init script reads password and creates admin user
- REST API accessible with Basic Authentication
- Password **automatically pushed** to git repository (`jenkins-access`) on startup

**No CASC/Groovy Init Scripts for Job Creation:**
- PARETO: Not needed for simple CI setup
- Job created via REST API (`3-Create-ThorgCI-Job.ps1`)

## Troubleshooting

**Error: "This script requires Administrator privileges"**
- Run PowerShell as Administrator

**Error: "Jenkins WAR not found"**
- Run `.\1-Install-Jenkins.ps1` first

**Jenkins won't start**
- Verify Java is installed: `java -version`
- Check if port 8080 is already in use
- Check Jenkins logs in `C:\Jenkins\` directory

**Can't access http://localhost:8080**
- Verify Jenkins started successfully (no errors in console)
- Check Windows Firewall settings
- Try http://127.0.0.1:8080 instead
