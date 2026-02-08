# Push Windows Jenkins password to git repository
# Mirrors the bash function jenkins.windows.update_password()

param(
    [Parameter(Mandatory=$true)]
    [string]$Password
)

$ErrorActionPreference = "Stop"

$REPO_URL = "git@gitlab.com:thorg/jenkins-access.git"
$REPO_DIR = "$env:USERPROFILE\.jenkins-access"
$PASSWORD_FILE = "$REPO_DIR\windows\jenkins-windows-password.txt"

function Ensure-RepoExists {
    if (Test-Path $REPO_DIR) {
        Write-Host "Jenkins access repository exists. Pulling latest changes..."
        Push-Location $REPO_DIR
        try {
            git pull origin main
            if ($LASTEXITCODE -ne 0) {
                throw "Failed to pull latest changes from Jenkins access repository"
            }
        } finally {
            Pop-Location
        }
    } else {
        Write-Host "Jenkins access repository does not exist. Cloning from $REPO_URL..."
        git clone $REPO_URL $REPO_DIR
        if ($LASTEXITCODE -ne 0) {
            throw "Failed to clone Jenkins access repository"
        }
    }
    Write-Host "Jenkins access repository is ready at $REPO_DIR"
}

function Update-PasswordFile {
    param([string]$Password)

    # Ensure windows directory exists
    $windowsDir = Split-Path -Parent $PASSWORD_FILE
    if (-not (Test-Path $windowsDir)) {
        New-Item -ItemType Directory -Path $windowsDir -Force | Out-Null
    }

    # Write password to file (no trailing newline to match bash echo behavior)
    [System.IO.File]::WriteAllText($PASSWORD_FILE, $Password)
    Write-Host "Updated password file: $PASSWORD_FILE"
}

function Push-Changes {
    param([string]$CommitMessage)

    Push-Location $REPO_DIR
    try {
        # Check if there are changes to commit
        $status = git status --porcelain
        if ($status) {
            git add .
            if ($LASTEXITCODE -ne 0) {
                throw "Failed to stage changes"
            }

            git commit -m $CommitMessage
            if ($LASTEXITCODE -ne 0) {
                throw "Failed to commit changes"
            }

            git push origin main
            if ($LASTEXITCODE -ne 0) {
                throw "Failed to push changes"
            }

            Write-Host "Successfully pushed changes to Jenkins access repository" -ForegroundColor Green
        } else {
            Write-Host "No changes to commit (password unchanged)"
        }
    } finally {
        Pop-Location
    }
}

# Main execution
Write-Host "=== Pushing Windows Jenkins Password to Git ===" -ForegroundColor Cyan
Write-Host ""

Ensure-RepoExists
Update-PasswordFile -Password $Password
Push-Changes -CommitMessage "Update Windows Jenkins password"

Write-Host ""
Write-Host "Windows Jenkins password has been updated and pushed successfully" -ForegroundColor Green
