# Pipeline Scripts

CI/CD pipeline scripts executed by Jenkins jobs. Each script follows a consistent structure with environment setup, execution, and error validation.

## Architecture

### Script Structure Pattern

All pipeline scripts follow this pattern:

```bash
source "_jenkins_env_source.sh"  # Environment setup
main() {
  # Core logic
  source "_jenkins_source_at_end.sh"  # Error validation
}
main "${@}" || exit 1
```

### Core Infrastructure Files

| File | Purpose |
|------|---------|
| `_jenkins_env_source.sh` | Sets environment variables (JAVA_HOME, ANDROID_HOME, THORG paths), sources thorg-env.sh, runs environment checks |
| `_jenkins_env_check.sh` | Validates required environment (Bash 5+, JAVA versions, THORG_ROOT, ANDROID_HOME, etc.) |
| `_jenkins_source_at_end.sh` | Validates no errors occurred via `gt.throw.validate_no_errors_in_file_and_exit` |
| `.jenkins_template.sh` | Template for creating new pipeline scripts |

## Pipeline Scripts

### Build Pipelines

| Script | Purpose |
|--------|---------|
| `jenkins_execute_build_kotlin.sh` | Builds Kotlin multiplatform libraries via `_build_kotlin.sh` with integration tests enabled |
| `jenkins_execute_build_vsc_typescript.sh` | Builds VSCode extension via `_build_vsc.sh` |
| `jenkins_execute_release.sh` | Full release build with integration and load tests (excludes local git server tests) |

### Testing Pipelines

| Script | Purpose |
|--------|---------|
| `jenkins_execute_sanity_check.sh` | Quick sanity check via `sanity_check.sh` |
| `jenkins_execute_percentile_tests.sh` | Runs percentile-based performance/SLA tests with configurable multiplier |

### Maintenance Pipelines

| Script | Purpose |
|--------|---------|
| `jenkins_execute_clean.sh` | Runs `clean.sh` to clean build artifacts |
| `jenkins_clean_up_box.sh` | Age-based cleanup of temp files, output dirs, and Jenkins build history |
| `jenkins_clean_up_box_hard.sh` | Aggressive cleanup: removes all test temp files and gradle daemon logs |
| `jenkins_format_code_and_push.sh` | Formats code and pushes to master |
| `jenkins_hi_world.sh` | Simple test job for verifying Jenkins connectivity |

### Repository Initialization

| File | Purpose |
|------|---------|
| `repo_init/jenkins_init_repository.sh` | Special bootstrap script that runs `init.sh` before sourcing environment, resets workspace to origin/master |

## Subdirectories

| Directory | Purpose |
|-----------|---------|
| `impl/percentile/` | Implementation details for percentile tests (discovers and runs `*Percentile*Test.kt` files) |
| `repo_init/` | Repository initialization (isolated due to chicken-and-egg problem with environment) |

## Key Environment Variables

Set by `_jenkins_env_source.sh`:

- `JAVA_HOME`, `JAVA_21_HOME`, `JAVA_17_HOME`, `JAVA_11_HOME`, `JAVA_8_HOME` - Java versions via symlinks
- `ANDROID_HOME` - Android SDK location
- `THORG_ROOT`, `THORG_WORKSPACE_DIR`, `THORG_VAULT` - Project paths
- `ASGARD_IS_IOS_INCLUDED` - iOS build flag (disabled for CI)
- `_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY` - Error handling mode (uses exit instead of process group interrupt)

## Error Handling

Pipeline uses error file mechanism instead of process group interrupts (which would kill Jenkins). Errors are tracked in a file and validated at script end via `_jenkins_source_at_end.sh`.
