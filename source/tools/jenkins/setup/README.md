# Native Jenkins Installation for macOS

This repository contains scripts to install, configure, and manage Jenkins natively on macOS without Docker (Docker was not used due to images running in Linux).

## Prerequisites

- MacOS operating system
- MacOS setup to build THORG_ROOT
- Administrative privileges (for some installation steps)
- SSH key for GitLab Access (default: `~/.ssh/id_rsa`)

## Installation
```bash
./re-install-start.sh
```

## Start:
### Start jenkins:
./[start-jenkins.sh](start-jenkins.sh)

With the above you can access Jenkins at http://localhost:8080

Now you can set up `cloudflare` to access Jenkins from anywhere.

### Setup public endpoint
Then run `${THORG_ROOT:?}/source/tools/jenkins/setup/cloudflare/setup-tunnel.sh` to setup public endpoint (needs to be done under TMUX).

## Open in browser from any machine:
```bash
jenkins.open_in_web_browser
```
