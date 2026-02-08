__gt__post_source(){
  # Set 'throw' to [exit $_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE]
  # instead of calling interrupt.
  #
  # ## WHen we set this:
  # is_under_ai_agent: AI agent prefers we just if operations fail.
  # is_under_jenkins: VERY much needs this otherwise Jenkins will
  #                   get halted in an ugly way.
  #
  # ## Limitation of this approach
  # - [⚠Exit Is Not as Strong as You Think when it comes to stopping](http://www.glassthought.com/notes/r8w67eqnju1vniwqi6pk88i)
  if is_under_ai_agent || is_under_jenkins; then
    export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE:?}"
  fi
}

__gt__source(){
  if [[ -z "${GT_BASH_ENV}" ]]; then
    echo "GT_BASH_ENV is not set. Set it to point to path of .../glassthought-bash-env directory "
    return 1
  fi

  # Find all files in modules directory and subdirectories (excluding .test.sh files)
  # Sort them to ensure consistent ordering (0_0, 0_1, file.sh, etc.)
  while IFS= read -r -d '' file; do
    # shellcheck disable=SC1090
    source "${file:?}"
  done < <(find "${GT_BASH_ENV:?}"/modules -type f -name "*.sh" ! -name "*.test.sh" -print0 | sort -z)
}

glassthought_env_main() {
  __gt__source || return 1
  __gt__post_source || return 1
}
glassthought_env_main
