# Require Bash 5+ for nameref (local -n) and parameter transformation (${*@Q}) features
if [[ "${BASH_VERSINFO[0]}" -lt 5 ]]; then
  echo "Error: Bash 5+ required, but found version ${BASH_VERSION}" >&2
  echo "On macOS, install with: brew install bash" >&2
  echo "Then ensure Homebrew's bash is in PATH before /bin/bash" >&2
  exit 1
fi

{
  command -v brew || throw "Brew is not installed"
  command -v java || throw "Java is not installed"
  brew install jenkins-lts || throw "Failed to install Jenkins"
} >&2

# JENKINS_HOME must be set externally (e.g., in /usr/local/workplace/thorg-root/shell/env/modules/jenkins.sh)
if [[ -z "${JENKINS_HOME}" ]]; then
  throw "JENKINS_HOME is not set. Please set it before running Jenkins setup scripts."
fi

# Brew expects this there, I have attempted to change PList of brew to point to another
# directory but its troublesome.
export JENKINS_ENVIRONMENT="$JENKINS_HOME/jenkins.environment"
# Determine Homebrew prefix based on architecture
export BREW_PREFIX
[[ -z "${BREW_PREFIX}" ]] && BREW_PREFIX=$(brew --prefix)
export JENKINS_WAR=${BREW_PREFIX:?}/opt/jenkins-lts/libexec/jenkins.war
export JENKINS_CLI_JAR
[[ -z "${JENKINS_CLI_JAR}" ]] && JENKINS_CLI_JAR="$(brew list jenkins-lts | grep '\.jar$')"
export JENKINS_PLIST_PATH="${BREW_PREFIX:?}/opt/jenkins-lts/homebrew.mxcl.jenkins-lts.plist"
export JENKINS_URL="http://localhost:8080"
export ADMIN_USER="admin"

# Colors for output
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color


# Need to redefine due to SUDO usage.
throw() {
  echo "Failed: ${*}"
  exit 1
}
export -f throw
