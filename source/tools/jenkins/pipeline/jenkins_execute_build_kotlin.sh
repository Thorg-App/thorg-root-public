#!/usr/bin/env bash

source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_env_source.sh" || {
  echo "❌ Failed to source _jenkins_env_source.sh"
  exit 1
}

main() {
  echo
  echo "--------------------------------------------------------------------------------"
  echo "▶️ Starting MAIN (build.sh)..."

  export ASGARD_RUN_INTEG_TESTS="${TRUE_STR:?}"
  export ASGARD_RUN_LOAD_INTEG_TESTS="${FALSE_STR:?}"

  thorg.env.print_env_variables

  cdi "${THORG_ROOT:?}"
  eai2 ./_build_kotlin.sh

  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_source_at_end.sh" || exit 1
}

main "${@}" || exit 1






