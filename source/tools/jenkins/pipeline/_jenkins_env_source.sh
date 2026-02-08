# Most of these environment variables are going to be checked by the script at start.
# _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY will not be auto-checked to allow running:
#
# - ./jenkins_execute_sanity_check.sh
# - ./jenkins_execute_build_kotlin.sh
#
# locally without quitting the terminal on failure.

# ASGARD_TURN_OFF_SAY: We don't want to hear Jenkins saying things were successful or not.
export ASGARD_TURN_OFF_SAY="true"

# THORG_WORKSPACE_DIR: At this time, it is needed by thorg-server, but in the future,
# it may no longer be an environment variable.
export THORG_WORKSPACE_DIR="${THORG_ROOT:?}/submodules/thorg-submodule-test-data"


# We only need java 21 now
export JAVA_21_HOME=${HOME:?}/symlinks/JAVA_21_HOME


# GREP_OPTIONS: Prevents GlassThought Bash environment checks from complaining.
export GREP_OPTIONS="--line-buffered"

# THORG_VAULT: Ensures thorg-env.sh sources successfully by defining a thorg vault variable.
export THORG_VAULT="${THORG_ROOT:?}/dendron_notes/thorg-vault"

# _GT_CDI__PERFORM_IS_PIPED_CHECK: Makes 'cdi' skip the is_piped check, since when running under Jenkins,
# is_piped appears as true.
export _GT_CDI__PERFORM_IS_PIPED_CHECK=1

# Use Java 21 as the default version for all builds
export JAVA_HOME="${JAVA_21_HOME:?}"

# _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY: We don't want to interrupt as the current interrupt
# (within throw) in GlassThought interrupts the process group, shutting down Jenkins.
# Possibly a more tame interrupt would be okay, but 'exit 1' should be sufficient to fail the build.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=0

# Load environment variables from thorg-env.sh
source "${THORG_ROOT:?}/shell/env/thorg-env.sh" || exit 1

# Perform environment check
"${THORG_ROOT:?}"/source/tools/jenkins/pipeline/_jenkins_env_check.sh || exit 1

# [ASGARD_IS_IOS_INCLUDED](thorg://notes/omot9jwqa7ocb2bf2hr3d44)
# 
# @AnchorPoint("anchor_point.Ycvvp1jI6tJORQQZwsjTlvK1")
export ASGARD_IS_IOS_INCLUDED="${FALSE_STR:?}"

# Needed for execution of browser tests (ChromeHeadless uses CHROME_BIN, ChromiumHeadless uses CHROMIUM_BIN)
export CHROMIUM_BIN="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
export CHROME_BIN="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

# Prepare the environment for usage of _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=0
# by relying on error file to be checked at end of the script.
#
# [_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY](thorg://notes/p90wgpmnwcn329y29nv81yh)
gt.throw.clear_error_file || {
  echo "Could not clear error file"
  exit 1
}

# NOTE: SDK man asks to be at the end of .bashrc but we don't have bashrc during
# jenkins so we source it at the end of our _jenkins_env_source.sh
#
# SDKMAN - for SDK tools on PATH (gradle, kotlin, etc.)
export SDKMAN_DIR="$HOME/.sdkman"
[[ -s "$HOME/.sdkman/bin/sdkman-init.sh" ]] && source "$HOME/.sdkman/bin/sdkman-init.sh"

# Re-assert JAVA_HOME after SDKMAN (SDKMAN may override it)
export JAVA_HOME="${JAVA_21_HOME:?}"
