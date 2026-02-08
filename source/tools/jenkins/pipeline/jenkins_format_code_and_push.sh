#!/usr/bin/env bash

source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_env_source.sh" || {
  echo "❌ Failed to source _jenkins_env_source.sh"
  exit 1
}


main_impl() {
  cdi "${THORG_ROOT:?}"
  eai2 git.is_clean
  eai2 ./format_code.sh
  eai2 thorg_dev.post_build.push_master_without_auto_merge.kt "[FORMATTED_CODE]"
}

main() {
  echo
  echo "--------------------------------------------------------------------------------"
  echo "▶️ Starting [$0]..."

  main_impl

  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_source_at_end.sh" || exit 1
}

main "${@}" || exit 1






