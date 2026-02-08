#!/usr/bin/env bash

source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_env_source.sh" || {
  echo "❌ Failed to source _jenkins_env_source.sh"
  exit 1
}

main() {
  echo
  echo "--------------------------------------------------------------------------------"
  echo "▶️ Starting MAIN (release.sh)..."

  # Turn off integration tests that rely on local GIT server:
  # Why: we aren't currently aiming to launch with GIT modifying operations we will set
  # this to false to get ./release.sh going on the CI server, with less dependencies.
  # Made a quick note on this in [Local Git server Turned off in CI](thorg://notes/237fd7r9ku10pirxehdbg6f)
  export ASGARD_RUN_LOCAL_GIT_SERVER_INTEG_TEST="${FALSE_STR:?}"

  # Make sure the other env variables are set to TRUE, release scripts should already
  # set these themselves, but just as sanity check we will set these to true to start out.
  export ASGARD_RUN_INTEG_TESTS="${TRUE_STR:?}"
  export ASGARD_RUN_LOAD_INTEG_TESTS="${TRUE_STR:?}"

  cdi "${THORG_ROOT:?}"
  eai2 ./release.sh

  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_source_at_end.sh" || exit 1
}

main "${@}" || exit 1






