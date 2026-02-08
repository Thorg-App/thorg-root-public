# Making this be included very early so that it can be used in later modules
# (for print functionality etc..)
glassthought-env-includer_MAIN() {
  # [THORG_GLASSTHOUGHT_BASH_ALREADY_SOURCED_EXTERNALLY_AND_SHOULD_BE_SKIPPED_IN_THORG](thorg://notes/8e8hiwbi4vccp6gnnnr8835)
  # @AnchorPoint("anchor_point.GhTKsD5G9iJHnCVsF7bYvEvB")
  if [[ "${THORG_GLASSTHOUGHT_BASH_ALREADY_SOURCED_EXTERNALLY_AND_SHOULD_BE_SKIPPED_IN_THORG:-}" == "0" ]]; then
    # -z: returns true when value is empty.
    if [[ -z "${GT_BASH_ENV}" ]]; then
      throw "GT_ALREADY_SOURCED_EXTERNALLY_AND_SHOULD_BE_SKIPPED_IN_THORG is set to true BUT GT_BASH_ENV was not defined."
    fi

    echo.log "⤵️ Skipping Thorg source of glass thought due to GT_ALREADY_SOURCED_EXTERNALLY_AND_SHOULD_BE_SKIPPED_IN_THORG=\$TRUE"
    return 0
  fi

  # --------------------------------------------------------------------------------
  export GT_BASH_ENV="${THORG_ROOT:?}/shell/glassthought-bash-env"

  if [[ ! -d "${GT_BASH_ENV}" ]]; then
    echo "Directory ${GT_BASH_ENV} does NOT exists. Will attempt to initialize submodules"

    git submodule update --init --recursive || {
      echo "FAILED to initialize submodules. Please check your git configuration."

      return 1
    }

    echo "Finished with submodule init."
  fi

  source "${GT_BASH_ENV:?}/glassthought-env.sh" || {
    echo "Failed to source [${GT_BASH_ENV}/glassthought-env.sh]"
    return 1
  }

  echo.dim "${color_green:?}Finished sourcing [${GT_BASH_ENV}/glassthought-env.sh]" >&2
}
export -f glassthought-env-includer_MAIN


