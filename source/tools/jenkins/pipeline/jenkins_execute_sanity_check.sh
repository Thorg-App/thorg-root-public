#!/usr/bin/env bash

source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_env_source.sh" || {
  echo "❌ Failed to source _jenkins_env_source.sh"
  exit 1
}

# This file will be executed by pipeline defined in [Jenkinsfile].
main() {
  echo
  echo "--------------------------------------------------------------------------------"
  echo "▶️ Starting MAIN (sanity check)..."

  thorg.env.print_env_variables
  cdi "${THORG_ROOT:?}"
  echo "CURRENT_COMMIT_HASH=[$(git rev-parse HEAD)]"
  echo "--------------------------------------------------------------------------------"

  cdi "${THORG_KOTLIN_MP_ROOT:?}"

  cdi "${THORG_ROOT:?}"
  eai2 ./sanity_check.sh

  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_source_at_end.sh" || exit 1
}

main "${@}" || exit 1






