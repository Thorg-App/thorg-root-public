# SCM Polling Implementation - Private Notes

## Implementation Details

### Technical Decisions

#### SCM Trigger Configuration
- Used `H/5 * * * *` instead of `*/5 * * * *`
  - `H` provides hash-based distribution to prevent all jobs from polling simultaneously
  - Jenkins best practice for distributed load
  - Still checks approximately every 5 minutes, but with slight offset

- Set `ignorePostCommitHooks` to `false`
  - Allows future webhook integration without reconfiguration
  - Doesn't interfere with polling behavior
  - More flexible for future enhancements

### Files Modified
1. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/tools/jenkins_windows/setup/jenkins/3-Create-ThorgCI-Job.ps1`
   - Line 105-110: Added SCMTrigger configuration in job XML

2. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/tools/jenkins_windows/README.md`
   - Lines 91-97: Added "Automatic Builds" subsection

### Principles Applied
- **KISS**: Simple, straightforward implementation
- **DRY**: Reused existing XML structure pattern
- **Explicit**: Clear documentation of polling schedule and behavior
- Followed existing code patterns in the PowerShell script

### Potential Future Enhancements (NOT implemented)
- Webhook-based triggers for instant builds (would need GitLab webhook setup)
- Configurable polling interval via parameter
- Email notifications on build failures
- Branch-specific polling configurations

### Notes for Future Iterations
- The job must be recreated (using `-Recreate` flag) for existing jobs to pick up SCM polling
- SCM polling doesn't require additional Jenkins plugins (part of core)
- Polling schedule can be verified in Jenkins UI under job configuration
- The first poll happens within 5 minutes of job creation
