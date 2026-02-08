#!/usr/bin/env bash

source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_env_source.sh" || {
  echo "❌ Failed to source _jenkins_env_source.sh"
  exit 1
}

main_impl() {
  eai2 rm -rf /tmp/asgard_test

  echo.green "Cleaning up gradle daemon logs"
  find ~/.gradle/daemon -type f -name 'daemon-*.log' -print -delete

  # Hard clean temporary files that were created.
  eai2 glassthought_bash_hard_clean_tmp_files

  # Validate that we have disk space at the end of clean.
  #
  # This clean runs at the end and if we didn't have enough disk space here,
  # then the next build is likely to fail as well, so we would like to know about
  # this sooner rather than later.
  #
  # Running out of disk space has very undesired qualities on a Mac.
  eai2 check_free_disk_space_is_above_x_percent 20
}

main() {
  echo
  echo "--------------------------------------------------------------------------------"
  echo "▶️ Starting clean up box script (HARD)..."

  main_impl

  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_source_at_end.sh" || exit 1
}

main "${@}" || exit 1






