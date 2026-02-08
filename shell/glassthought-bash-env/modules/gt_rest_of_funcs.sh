
gt.sandbox.checkout.commit.cleanly() {
  gt.sandbox.checkout.commit "$1" || return 1

  git.clean_removeUntrackedFiles || return 1
}
export -f gt.sandbox.checkout.commit.cleanly

gt.sandbox.install-tools() {
  cmd.run.announce "brew install cmake" || return 1
}
export -f gt.sandbox.install-tools

gt.sandbox.init-full() {
  gt.sandbox.checkout.latest-main.cleanly || return 1

  gt.sandbox.install-tools || return 1
}
export -f gt.sandbox.init-full

gt.sandbox.checkout.latest-main() {
  cd.glassthought.sandbox || return 1
  git.is_clean.announce || return 1

  cmd.run.announce "git checkout main" || return 1
  cmd.run.announce "git pull origin main" || return 1
}
export -f gt.sandbox.checkout.latest-main

gt.sandbox.checkout.latest-main.cleanly() {
  gt.sandbox.checkout.latest-main || return 1

  git.clean_removeUntrackedFiles || return 1
}
export -f gt.sandbox.checkout.latest-main.cleanly

gt.sandbox.checkout.commit() {
  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": given commit hash from glassthought-sandbox repo. Checks out the commit."
    echo ""
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} 1e9cd6a"
    return 1
  fi
  local commit_hash="$1"

  cd.glassthought.sandbox || return 1
  git.is_clean.announce || return 1

  git.submodule.init_and_update_recursive || return 1

  # Check if commit does not exist using rev parse
  if ! git rev-parse ${commit_hash}; then
    echo "Commit ${commit_hash:?} does not exist locally."

    # If we didnt find the commit we wanted we will try to pull
    # the latest changes and see if that resolves getting the commit has.
    cmd.run.announce "git fetch origin" || return 1

    if ! git rev-parse ${commit_hash}; then
      echo.yellow "Commit ${commit_hash:?} does not exist locally after pulling latest changes."
      return 1
    fi
  fi

  git checkout -b "sandbox-commit-${commit_hash}" \
  || git checkout "sandbox-commit-${commit_hash}" \
  || return 1

  git reset --hard "${commit_hash}" || return 1

  echo ""
}
export -f gt.sandbox.checkout.commit

pwd.verify.within.dir() {
  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": given directory. Verifies that we are within that directory (somewhere underneath it)."
    echo ""
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} /some-dir"
    return 1
  fi

  # Simplified just to check for match of given path
  if pwd | grep -q "${1}"; then
    return 0
  else
    echo.red "Current directory is NOT within ${1}. PWD=$(pwd)"
    return 1
  fi
}
export -f pwd.verify.within.dir

# GT_SANDBOX_PREFIXED_PWD is set if succesfull
# GT_SANDBOX_PREFIXED_PWD is NOT `cd $GT_SANDBOX_PREFIXED_PWD` friendly.
_gt.sandbox.set.GT_SANDBOX_PREFIXED_PWD() {
  pwd.verify.within.dir "${GT_SANDBOX_REPO}" || return 1

  # Set input path variable
  input_path="$PWD"

  sandbox_repo_var_string='${GT_SANDBOX_REPO}'
  sed_expression="s|${GT_SANDBOX_REPO:?}|${sandbox_repo_var_string:?}|"

  # Replace string in input path
  result=$(echo "${input_path}" | sed "${sed_expression:?}")

  # Remove trailing slash if present
  result=${result%/}

  echo "GT_SANDBOX_PREFIXED_PWD=${result}"
  export GT_SANDBOX_PREFIXED_PWD="${result}"
}
export -f _gt.sandbox.set.GT_SANDBOX_PREFIXED_PWD

# Refer to help/gt.snapshot.md
gt.sandbox.snapshot.run() {
  gt.snapshot "$@" || return 1
}
export -f gt.sandbox.snapshot.run



gt.print.currentCommitToCheckout(){
  # Get current commit hash
  local current_commit_hash="$(git rev-parse --short HEAD)"

  _gt.sandbox.set.GT_SANDBOX_PREFIXED_PWD

  commit_msg_file="/tmp/glassthought-out.md" || return 1
  echo "" > "${commit_msg_file}"
  # Formulate message of second commit
  echo '```bash' >> "${commit_msg_file}"
  echo "gt.sandbox.checkout.commit ${current_commit_hash:?} \\" >> "${commit_msg_file}"
  echo "&& cd \"${GT_SANDBOX_PREFIXED_PWD:?}\"" >> "${commit_msg_file}"
  echo '```' >> "${commit_msg_file}"

  cat "${commit_msg_file}" | copy_announce
}
export -f gt.print.currentCommitToCheckout




