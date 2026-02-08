# Windows Jenkins Repository Initialization

This directory contains the repository initialization script for Windows Jenkins pipelines.

## Overview

The `Initialize-Repository.ps1` script prepares the git repository for Windows Jenkins builds. It runs at the start of the pipeline, before the thorg environment is fully initialized.

## What It Does

The initialization script performs the following operations:

1. **Submodule Initialization** - Runs `git submodule update --init --recursive` to ensure all submodules are available
2. **Workspace Cleanup** - Resets the workspace to a clean `origin/master` state
3. **Diagnostics Output** - Prints commit details and environment variables for troubleshooting

## Usage

### From Jenkinsfile

```groovy
stage('Initialize Repository') {
    steps {
        powershell '''
            $env:THORG_ROOT = "${env:WORKSPACE}"
            & "${env:THORG_ROOT}\\source\\tools\\jenkins_windows\\pipeline\\repo_init\\Initialize-Repository.ps1"
        '''
    }
}
```

### Manual Execution

```powershell
cd C:\path\to\thorg-root
.\source\tools\jenkins_windows\pipeline\repo_init\Initialize-Repository.ps1
```

## Scope and Limitations

### IN SCOPE (Current Implementation)

| Feature | Status |
|---------|--------|
| Git submodule initialization | Implemented |
| Git workspace cleanup (reset to origin/master) | Implemented |
| Commit hash and message printing | Implemented |
| Environment details printing | Implemented |

### OUT OF SCOPE (Future Enhancement)

The following features from the Mac equivalent (`jenkins_init_repository.sh`) are **deferred** because they require dependencies not yet available on Windows:

| Feature | Reason for Deferral |
|---------|---------------------|
| Running `init.sh` (ktlint, kotlin-mp initialization) | Bash script, needs PowerShell equivalent |
| Sourcing `_jenkins_env_source.sh` | Depends on thorg-env.sh and GlassThought utilities |
| GlassThought commands (`eai`, `cdi`, `git.is_clean`) | GlassThought not available on Windows |
| Sourcing `_jenkins_source_at_end.sh` | Depends on GlassThought |

### Why the Limited Scope?

The current implementation provides the **minimum viable functionality** for Windows Jenkins builds to succeed:

1. **Submodules are essential** - Without them, builds will fail
2. **Clean workspace prevents build errors** - Git reset ensures reproducible builds
3. **Diagnostics help debugging** - Commit and environment details aid troubleshooting

Full parity with the Mac setup requires one of the following:
- Porting GlassThought utilities to PowerShell
- Installing bash/WSL on Windows Jenkins nodes
- Creating PowerShell equivalents of thorg environment initialization

This can be implemented incrementally as Windows Jenkins usage grows.

## Comparison with Mac Setup

| Mac (`jenkins_init_repository.sh`) | Windows (`Initialize-Repository.ps1`) |
|-------------------------------------|----------------------------------------|
| Runs `init.sh` (ktlint, kotlin-mp) | NOT IMPLEMENTED - requires bash |
| Sources thorg-env.sh | NOT IMPLEMENTED - requires GlassThought |
| Uses `cdi`, `eai`, `git.is_clean` | NOT IMPLEMENTED - uses native PowerShell/git |
| Submodule initialization | IMPLEMENTED - native git command |
| Git workspace cleanup | IMPLEMENTED - native git commands |
| Prints commit details | IMPLEMENTED - native git commands |
| Prints environment variables | IMPLEMENTED - native PowerShell |

## Error Handling

The script uses PowerShell's strict error handling:

- `$ErrorActionPreference = "Stop"` - Any cmdlet error stops execution
- `$LASTEXITCODE` checks after git commands - Ensures git operations succeeded
- Clear error messages - Identifies which operation failed

If the script fails, the Jenkins build will stop immediately, preventing builds from running with incomplete initialization.

## Related Documentation

- Mac repo init: `/source/tools/jenkins/pipeline/repo_init/jenkins_init_repository.sh`
- Windows Jenkins setup: `/source/tools/jenkins_windows/README.md`
- Plan document: `.ai_out/windows-jenkins-enhancement/PLAN.md`
