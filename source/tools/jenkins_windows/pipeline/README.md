# Pipeline Scripts

This directory contains pipeline-related scripts and utilities for Windows Jenkins.

## Directory Structure

- `repo_init/` - Repository initialization scripts

## Repository Initialization

The `repo_init/Initialize-Repository.ps1` script is called by `Jenkinsfile.windows` to prepare the workspace:

- Initializes git submodules
- Resets workspace to clean `origin/master` state
- Prints commit and environment diagnostics

See `repo_init/README.md` for scope details and future enhancements.

## Automated Job Creation (Recommended)

Use the automated setup script:

```powershell
cd setup/jenkins
.\3-Create-ThorgCI-Job.ps1
```

This creates a job named `thorg-ci-windows` that uses Git SCM to checkout the repository and run `Jenkinsfile.windows`.

## Manual Job Creation (Alternative)

If you need to create a job manually:

1. Start Jenkins (`setup/jenkins/2-Start-Jenkins.ps1`)
2. Navigate to http://localhost:8080
3. Create new Pipeline job:
   - Click "New Item"
   - Enter name: "thorg-ci-windows" (or your preferred name)
   - Select "Pipeline"
   - Click OK
4. Configure pipeline:
   - **Option A:** Pipeline script from SCM (recommended)
     - SCM: Git
     - Repository URL: `https://gitlab.com/thorg/thorg-root.git`
     - Script Path: `Jenkinsfile.windows`
   - **Option B:** Pipeline script (direct paste)
     - Copy contents from `/Jenkinsfile.windows`
     - Paste into Pipeline script text area
5. Save and click "Build Now"

## See Also

- `/Jenkinsfile.windows` - Windows pipeline definition
- `repo_init/README.md` - Repository initialization details
- `setup/jenkins/README.md` - Jenkins setup documentation
