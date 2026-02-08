#!/usr/bin/env bash

source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_env_source.sh" || {
  echo "❌ Failed to source _jenkins_env_source.sh"
  exit 1
}


main_impl() {
  :
}

main() {
  echo
  echo "--------------------------------------------------------------------------------"
  echo "▶️ Starting [$0]..."

  main_impl

  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_source_at_end.sh" || exit 1
}

main "${@}" || exit 1






