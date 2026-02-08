#!/usr/bin/env bash

source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_env_source.sh" || {
  echo "❌ Failed to source _jenkins_env_source.sh"
  exit 1
}


main_impl() {
  eai2 ${THORG_VSCODE_ROOT:?}/jenkins_runs_this_as_part_of_ts_step.sh
}

main() {
  echo
  echo "--------------------------------------------------------------------------------"
  echo "▶️ Starting [$0]..."

  main_impl

  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_source_at_end.sh" || exit 1
}

main "${@}" || exit 1






