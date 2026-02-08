# Jenkins Setup

Installation, configuration, and lifecycle management scripts for native Jenkins deployment using Homebrew.

## Overview

Installs Jenkins LTS natively (without Docker) using Homebrew, configures it for the THORG project with:
- Configuration as Code (CasC) for declarative setup
- Groovy init scripts for security and job creation
- SSH key-based GitLab authentication
- Java version symlinks for multi-version support

## Quick Start

```bash
./re-install-start.sh  # Full installation
./start-jenkins.sh     # Start Jenkins (http://localhost:8080)
```

## Lifecycle Scripts

| Script | Purpose |
|--------|---------|
| `re-install-start.sh` | Complete setup: uninstall, install, symlinks, start, plugins, restart |
| `install-jenkins.sh` | Creates JENKINS_HOME, copies configs, sets up SSH keys, creates environment file |
| `start-jenkins.sh` | Starts Jenkins via brew services (with fallback to direct java -jar) |
| `stop-jenkins.sh` | Graceful stop via brew services with process kill fallback |
| `uninstall-jenkins.sh` | Removes Jenkins via brew, optionally removes JENKINS_HOME |
| `update-jenkins.sh` | Updates Jenkins via brew upgrade, backs up configs |
| `restart.sh` | Simple restart wrapper |

## Configuration Scripts

| Script | Purpose |
|--------|---------|
| `verify-prerequisites.sh` | Checks: Homebrew, Java 11+, SSH key, curl, disk space |
| `setup-symlink.sh` | Creates `~/symlinks/JAVA_*_HOME` symlinks for JAVA_21, 17, 11, 8 |
| `install-plugins.sh` | Installs plugins from `plugins.txt` via Jenkins CLI, executes groovy init scripts |
| `get_plugin_versions.sh` | Retrieves current plugin versions |
| `_check_plugins.sh` | Plugin validation helper |

## Configuration Files

| File | Purpose |
|------|---------|
| `jenkins-casc.yaml` | Jenkins Configuration as Code: security realm, admin user, SSH credentials |
| `plugins.txt` | Required plugins: git, workflow-aggregator, blueocean, gradle, gitlab-plugin, etc. |
| `_env_setup_source_me.sh` | Environment variables: JENKINS_HOME, JENKINS_WAR, JENKINS_CLI_JAR, JENKINS_URL |

## Groovy Init Scripts (`init.groovy.d/`)

| Script | Purpose |
|--------|---------|
| `init-security.groovy` | Skips setup wizard, marks installation complete |
| `create-thorg-job.groovy` | Creates/updates `thorg-ci` pipeline job with GitLab SCM polling (every minute) |

## Directory Structure Created

```
$JENKINS_HOME/
├── .ssh/                  # SSH keys for GitLab
│   ├── id_rsa
│   └── known_hosts
├── casc_configs/          # CasC YAML configs
│   └── jenkins.yaml
├── init.groovy.d/         # Groovy startup scripts
├── jenkins.environment    # Environment variables for Jenkins
├── plugins/               # Installed plugins
└── workspace/             # Job workspaces
    └── thorg-root/

~/symlinks/                # Java version symlinks
├── JAVA_21_HOME -> ...
├── JAVA_17_HOME -> ...
├── JAVA_11_HOME -> ...
└── JAVA_8_HOME -> ...
```

## Key Environment Variables

Set by `_env_setup_source_me.sh`:

| Variable | Purpose |
|----------|---------|
| `JENKINS_HOME` | Jenkins home directory |
| `JENKINS_WAR` | Path to jenkins.war |
| `JENKINS_CLI_JAR` | Path to Jenkins CLI jar for remote management |
| `JENKINS_URL` | Jenkins URL (default: http://localhost:8080) |
| `JENKINS_ENVIRONMENT` | Path to environment file sourced by Jenkins |
| `BREW_PREFIX` | Homebrew prefix (architecture-aware) |

## Credentials

- Default admin credentials: `admin` / `admin` (changed on first start)
- SSH key: `~/.ssh/id_rsa` (configurable via `SSH_KEY_PATH`)
- Credential ID in Jenkins: `gitlab-ssh-key`

## Subdirectories

| Directory | Purpose |
|-----------|---------|
| `cloudflare/` | Cloudflare tunnel setup for remote access |
| `init.groovy.d/` | Groovy scripts executed on Jenkins startup |
