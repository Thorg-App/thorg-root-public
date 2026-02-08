#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Commits the build log and merges to origin/master after successful pre-release testing.

.DESCRIPTION
    This script runs ONLY after all tests pass. It performs the following:

    1. Creates a release branch: <short_commit_hash>_windows_release
    2. Appends build results to build_log file
    3. Commits the build_log on the release branch
    4. Fetches origin/master to get latest changes
    5. Merges the release branch into origin/master
    6. Pushes origin/master

    Error handling: If git operations fail, errors are logged but do not fail
    the overall build (since all tests already passed).

.PARAMETER ThorgRoot
    The THORG_ROOT directory. If not provided, derives from script location.

.PARAMETER SetupResult
    Result of build box setup ("PASSED" or "FAILED").

.PARAMETER SetupDuration
    Duration of build box setup as TimeSpan.

.PARAMETER KotlinMpResult
    Result of Kotlin-MP tests ("PASSED" or "FAILED").

.PARAMETER KotlinMpDuration
    Duration of Kotlin-MP tests as TimeSpan.

.PARAMETER VscodeResult
    Result of VSCode Extension tests ("PASSED" or "FAILED").

.PARAMETER VscodeDuration
    Duration of VSCode Extension tests as TimeSpan.

.PARAMETER OverallDuration
    Total duration of all tests as TimeSpan.

.OUTPUTS
    Exit code 0 on success, 1 on failure.
    Note: Failures here are logged but should not block the overall release
    since all tests have already passed.
#>

param(
    [Parameter(Mandatory = $false)]
    [string]$ThorgRoot = $null,

    [Parameter(Mandatory = $true)]
    [ValidateSet("PASSED", "FAILED")]
    [string]$SetupResult,

    [Parameter(Mandatory = $true)]
    [TimeSpan]$SetupDuration,

    [Parameter(Mandatory = $true)]
    [ValidateSet("PASSED", "FAILED")]
    [string]$KotlinMpResult,

    [Parameter(Mandatory = $true)]
    [TimeSpan]$KotlinMpDuration,

    [Parameter(Mandatory = $true)]
    [ValidateSet("PASSED", "FAILED")]
    [string]$VscodeResult,

    [Parameter(Mandatory = $true)]
    [TimeSpan]$VscodeDuration,

    [Parameter(Mandatory = $true)]
    [TimeSpan]$OverallDuration
)

$ErrorActionPreference = "Stop"

# Load shared utilities and initialize
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
. (Join-Path $scriptDir "_shared_utilities.ps1")

$ThorgRoot = Initialize-ThorgScript -CallerScriptPath $MyInvocation.MyCommand.Path -ThorgRoot $ThorgRoot

Write-SectionHeader "Release Build Log Commit"

# ============================================================
# Constants
# ============================================================
$COMMIT_HASH_LENGTH = 15
$BUILD_LOG_RELATIVE_PATH = "source/tools/windows-build-scripts/build_log/build_log"

# ============================================================
# Helper Functions
# ============================================================

function Get-ShortCommitHash {
    <#
    .SYNOPSIS
        Gets the short commit hash (first N characters) of the current HEAD.
    #>
    param(
        [Parameter(Mandatory = $true)]
        [int]$Length
    )

    $fullHash = git rev-parse HEAD
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to get current commit hash"
    }
    return $fullHash.Substring(0, [Math]::Min($Length, $fullHash.Length))
}

function Format-BuildLogEntry {
    <#
    .SYNOPSIS
        Formats a single line entry for the build log.
    .OUTPUTS
        String in format: YYYY-MM-DD HH:MM:SS | <commit_hash_15> | Setup:PASSED(HH:MM:SS) KotlinMP:PASSED(HH:MM:SS) VSCode:PASSED(HH:MM:SS) | Total: HH:MM:SS
    #>
    param(
        [Parameter(Mandatory = $true)]
        [string]$CommitHash,

        [Parameter(Mandatory = $true)]
        [string]$SetupResult,

        [Parameter(Mandatory = $true)]
        [TimeSpan]$SetupDuration,

        [Parameter(Mandatory = $true)]
        [string]$KotlinMpResult,

        [Parameter(Mandatory = $true)]
        [TimeSpan]$KotlinMpDuration,

        [Parameter(Mandatory = $true)]
        [string]$VscodeResult,

        [Parameter(Mandatory = $true)]
        [TimeSpan]$VscodeDuration,

        [Parameter(Mandatory = $true)]
        [TimeSpan]$OverallDuration
    )

    $timestamp = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
    $setupDurStr = $SetupDuration.ToString('hh\:mm\:ss')
    $kotlinMpDurStr = $KotlinMpDuration.ToString('hh\:mm\:ss')
    $vscodeDurStr = $VscodeDuration.ToString('hh\:mm\:ss')
    $totalDurStr = $OverallDuration.ToString('hh\:mm\:ss')

    return "$timestamp | $CommitHash | Setup:$SetupResult($setupDurStr) KotlinMP:$KotlinMpResult($kotlinMpDurStr) VSCode:$VscodeResult($vscodeDurStr) | Total: $totalDurStr"
}

# ============================================================
# Main Logic
# ============================================================

# Track state for cleanup
$originalBranch = $null
$releaseBranchName = $null
$operationSucceeded = $false

try {
    Push-Location $ThorgRoot

    # Store original branch for restoration on failure
    $originalBranch = git rev-parse --abbrev-ref HEAD
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to get current branch name"
    }
    Write-Host "Original branch: [$originalBranch]" -ForegroundColor Gray

    # Step 1: Get short commit hash
    Write-Host "Getting current commit hash..." -ForegroundColor Gray
    $shortCommitHash = Get-ShortCommitHash -Length $COMMIT_HASH_LENGTH
    Write-Host "Commit hash: [$shortCommitHash]" -ForegroundColor Gray

    # Step 2: Create release branch (handle existing branch from previous run)
    $releaseBranchName = "${shortCommitHash}_windows_release"
    Write-Host "Creating release branch: [$releaseBranchName]" -ForegroundColor Gray

    # Check if branch already exists (from a previous failed run)
    $existingBranch = git branch --list $releaseBranchName
    if ($existingBranch) {
        Write-Host "Release branch already exists from previous run, removing..." -ForegroundColor Yellow
        git branch -D $releaseBranchName
        if ($LASTEXITCODE -ne 0) {
            throw "Failed to delete existing release branch [$releaseBranchName]"
        }
    }

    git checkout -b $releaseBranchName
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to create release branch [$releaseBranchName]"
    }

    # Step 3: Update build_log file
    Write-Host "Updating build_log..." -ForegroundColor Gray
    $buildLogPath = Join-Path $ThorgRoot $BUILD_LOG_RELATIVE_PATH
    $buildLogDir = Split-Path -Parent $buildLogPath

    if (-not (Test-Path $buildLogDir)) {
        New-Item -ItemType Directory -Path $buildLogDir -Force | Out-Null
    }

    $logEntry = Format-BuildLogEntry `
        -CommitHash $shortCommitHash `
        -SetupResult $SetupResult `
        -SetupDuration $SetupDuration `
        -KotlinMpResult $KotlinMpResult `
        -KotlinMpDuration $KotlinMpDuration `
        -VscodeResult $VscodeResult `
        -VscodeDuration $VscodeDuration `
        -OverallDuration $OverallDuration

    # Append to build_log (create if doesn't exist)
    Add-Content -Path $buildLogPath -Value $logEntry
    Write-Host "Build log entry: [$logEntry]" -ForegroundColor Gray

    # Step 4: Commit the build_log
    Write-Host "Committing build_log..." -ForegroundColor Gray
    git add $buildLogPath
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to stage build_log"
    }

    $commitMessage = "Windows pre-release build: $shortCommitHash"
    git commit -m $commitMessage
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to commit build_log"
    }

    # Step 5: Fetch origin/master
    Write-Host "Fetching origin/master..." -ForegroundColor Gray
    git fetch origin master
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to fetch origin/master"
    }

    # Step 6: Checkout master and merge the release branch
    Write-Host "Checking out master..." -ForegroundColor Gray
    git checkout master
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to checkout master"
    }

    # Verify local master is in sync with origin/master (safe alternative to git reset --hard)
    # This prevents accidental loss of unpushed commits or uncommitted changes
    $localMasterSha = git rev-parse master
    $remoteMasterSha = git rev-parse origin/master
    if ($localMasterSha -ne $remoteMasterSha) {
        throw "Local master [$localMasterSha] differs from origin/master [$remoteMasterSha]. Please sync manually before running release."
    }
    Write-Host "Master is in sync with origin/master" -ForegroundColor Gray

    Write-Host "Merging release branch into master..." -ForegroundColor Gray
    git merge $releaseBranchName -m "Merge $releaseBranchName into master"
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to merge release branch into master"
    }

    # Step 7: Push origin/master
    Write-Host "Pushing to origin/master..." -ForegroundColor Gray
    git push origin master
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to push to origin/master"
    }

    # Step 8: Clean up temporary release branch
    Write-Host "Cleaning up release branch..." -ForegroundColor Gray
    git branch -d $releaseBranchName
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Warning: Failed to delete release branch [$releaseBranchName]" -ForegroundColor Yellow
        # Non-fatal: branch deletion failure doesn't affect the release
    }

    $operationSucceeded = $true

    Write-Host ""
    Write-Host "Release build log committed and pushed successfully." -ForegroundColor Green
    Write-Host "Commit: [$shortCommitHash]" -ForegroundColor Gray
    exit 0
}
catch {
    Write-Host ""
    Write-Host "WARNING: Release commit stage failed: $_" -ForegroundColor Yellow
    Write-Host "This does not affect the release status - all tests passed." -ForegroundColor Yellow
    Write-Host "Manual intervention may be required to update the build log." -ForegroundColor Yellow
    exit 1
}
finally {
    # Restore original branch on failure to avoid leaving repo in unexpected state
    if (-not $operationSucceeded -and $originalBranch) {
        Write-Host "Restoring original branch: [$originalBranch]" -ForegroundColor Yellow
        git checkout $originalBranch 2>$null
        # Ignore checkout errors in finally block - best effort cleanup
    }
    Pop-Location
}
