# Initialize-Repository.ps1
# Repository initialization script for Windows Jenkins pipeline
#
# SCOPE:
# - Git submodule initialization
# - Git workspace cleanup (reset to origin/master)
# - Print commit and environment details for diagnostics
#
# DEFERRED (requires GlassThought or PowerShell equivalents):
# - Running init.sh (ktlint, kotlin-mp setup)
# - Sourcing thorg environment files
# - GlassThought commands (eai, cdi, git.is_clean)
#
# This script must run BEFORE thorg environment is fully initialized.
# Similar to Mac's jenkins_init_repository.sh, but scoped to git-only operations.

$ErrorActionPreference = "Stop"

function Print-CommitDetails {
    Write-Host ""
    Write-Host "--------------------------------------------------------------------------------"
    Write-Host "## Commit Details"
    Write-Host "### Commit HASH"
    git rev-parse HEAD
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to get commit hash"
    }

    Write-Host "### Commit Message"
    git log --format=%B -n 1 HEAD
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to get commit message"
    }
    Write-Host "--------------------------------------------------------------------------------"
}

function Print-EnvironmentDetails {
    Write-Host ""
    Write-Host "## Environment Details"
    Write-Host "BUILD_NUMBER: $env:BUILD_NUMBER"
    Write-Host "USERNAME: $env:USERNAME"
    Write-Host "USERPROFILE: $env:USERPROFILE"
    Write-Host "PWD: $(Get-Location)"
    Write-Host "JAVA_HOME: $env:JAVA_HOME"
    Write-Host ""
}

function Initialize-Submodules {
    Write-Host "Starting submodule init..."
    git submodule update --init --recursive
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to initialize submodules"
    }
    Write-Host "Finished with submodule init successfully."
}

function Reset-ToOriginMaster {
    Write-Host "Resetting workspace to clean origin/master state..."

    git checkout master
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to checkout master branch"
    }

    git fetch origin
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to fetch from origin"
    }

    git reset --hard origin/master
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to reset to origin/master"
    }

    # Verify clean state
    $status = git status --porcelain
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to check git status"
    }

    if ($status) {
        throw "Workspace is not clean after reset. Status: $status"
    }

    Write-Host "Workspace is clean."
}

function main {
    Write-Host ""
    Write-Host "================================================================================"
    Write-Host "Windows Jenkins Repository Initialization"
    Write-Host "================================================================================"
    Write-Host ""

    Initialize-Submodules
    Reset-ToOriginMaster
    Print-CommitDetails
    Print-EnvironmentDetails

    Write-Host "================================================================================"
    Write-Host "Repository initialization complete"
    Write-Host "================================================================================"
}

main
