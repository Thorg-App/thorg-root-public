#!/usr/bin/env bash

source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_env_source.sh" || {
  echo "❌ Failed to source _jenkins_env_source.sh"
  exit 1
}

SECONDS_IN_A_DAY=86400

# Days to keep the contents within /tmp/asgard_test directory that we are cleaning up.
DAYS_FOR_TMP_ASGARD_TEST_DIR=1

# Days to keep the contents of the [THORG_ROOT_OUT](thorg://notes/yay4wjbnepk1m0iivi9flhs)
DAYS_FOR_OUT_DIR=3

# Days to keep /Users/nickolaykondratyev/.jenkins/jobs/thorg-ci/builds
DAYS_FOR_JENKINS_JOBS_BUILDS=3

_clean_up_dir_looking_at_day_age_of_files(){
  local dir="${1:?dir}"
  local days="${2:?days}"

  local seconds_to_clean_up=$((days * SECONDS_IN_A_DAY))

  eai2 dir.mac.delete_old_items_by_seconds "${dir:?}" "${seconds_to_clean_up:?}"
}

main_impl() {
  # Don't nuke files in /tmp directory directly that you don't know of as MAC-OS
  # can be sensitive to this and can cause the system to be in very unhappy state.
  _clean_up_dir_looking_at_day_age_of_files /tmp/asgard_test "${DAYS_FOR_TMP_ASGARD_TEST_DIR:?}"

  # [THORG_ROOT_OUT](thorg://notes/yay4wjbnepk1m0iivi9flhs)
  _clean_up_dir_looking_at_day_age_of_files "${THORG_ROOT_OUT:?}" "${DAYS_FOR_OUT_DIR:?}"

  _clean_up_dir_looking_at_day_age_of_files /Users/nickolaykondratyev/.jenkins/jobs/thorg-ci/builds "${DAYS_FOR_JENKINS_JOBS_BUILDS:?}"

  # Validate that we have disk space at the end of clean.
  #
  # This clean will run at beginning of the pipeline and should block from starting
  # build processes that are likely can fill up the box to the point of box failing hard.
  #
  # Running out of disk space has very undesired qualities on a Mac.
  eai2 check_free_disk_space_is_above_x_percent 20
}

main() {
  echo
  echo "--------------------------------------------------------------------------------"
  echo "▶️ Starting clean up box script..."

  main_impl

  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_source_at_end.sh" || exit 1
}

main "${@}" || exit 1






