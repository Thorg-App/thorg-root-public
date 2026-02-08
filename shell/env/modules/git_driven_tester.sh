export GIT_DRIVEN_TESTER_TEST_DATA="${THORG_ROOT:?}/submodules/thorg-submodule-test-data"

_thorg__git_driven_tester__checkout_cleanly(){
  commit="${1:?commit to checkout in ${GIT_DRIVEN_TESTER_TEST_DATA:?} is expected as first argument}"

  cd "${GIT_DRIVEN_TESTER_TEST_DATA:?}" || return 1

  git.is_clean || {
    echo.red "git repo ${GIT_DRIVEN_TESTER_TEST_DATA:?} is not clean. Please commit or stash your changes."
    return 1
  }

  git checkout "${commit:?}" || return 1
}
export -f _thorg__git_driven_tester__checkout_cleanly
