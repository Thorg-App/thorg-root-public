# We cannot source:
# ```
# source "${THORG_ROOT:?}"/source/tools/jenkins/pipeline/_jenkins_env_source.sh
# ```
#
# Yet as _jenkins_env_source.sh sources ${THORG_ROOT:?}/shell/env/thorg-env.sh
# and this script is responsible for initialization ${THORG_ROOT:?} to be
# ready to be sourced. If we were to run that source we would run the source
# against the stale version of environment.
#
# Hence, in this script we have to avoid relying on glassthought like commands
# until we successfully "${THORG_ROOT}"/init.sh

_print_commit_details(){
  echo ""
  echo "--------------------------------------------------------------------------------"
  echo "## Commit Details"
  echo "### Commit HASH"
  git rev-parse HEAD

  echo "### Commit Message"
  git log --format=%B -n 1 HEAD
  echo "--------------------------------------------------------------------------------"
}

_print_non_commit_details(){
  echo "BUILD_NUMBER=${BUILD_NUMBER}"
  echo "USERNAME: $(whoami)"
  echo "USER: $(id -u)"
  echo "HOME: ${HOME}"
  echo "PWD: ${PWD}"
  echo "SHELL: ${SHELL}"
  echo "PATH: ${PATH}"
  echo "JAVA_HOME: ${JAVA_HOME}"
  echo "JAVA_21_HOME: ${JAVA_21_HOME}"
}

main() {
  echo "Running [${THORG_ROOT}/init.sh] before we source anything..."
  local init_sh_out_file="/tmp/init_sh_out.txt"
  "${THORG_ROOT}"/init.sh > "${init_sh_out_file:?}" 2>&1 || {
    echo "Failed to run [${THORG_ROOT}/init.sh]. Exiting (The output of init.sh was stored in [${init_sh_out_file:?}])"
    exit 1
  }

  echo ""
  echo "Now let's source the standard _jenkins_env_source.sh"
  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_env_source.sh" || exit 1

  # This is added in case some further along script that is meant to auto modify
  # the workspace fails. These commands should make it so the git workspace recovers
  # to the origin/master state.
  echo "Running commands for just in case workspace is not clean..."
  cdi "${THORG_ROOT:?}"
  eai2 git checkout master
  eai2 git fetch origin
  eai2 git reset --hard origin/master
  eai2 git.is_clean # And make sure we have a clean slate.

  _print_commit_details
  _print_non_commit_details

  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_source_at_end.sh" || exit 1
}

main "${@}" || exit 1
