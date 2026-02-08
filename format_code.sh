main() {
  if ! git.is_clean; then
    echo ""
    cli.ask_yes_or_no "You are attempting to run kt.lint_in_current_lib on a unclean GIT repository, this has a high risk of masking extra changes as code formatting changes. Do you want to continue? (The recommendation is to run this on a clean repository)" || {
      echo "Skipping code formatting"
      return 0
    }
  fi

  ei2 cd "${THORG_ROOT:?}"/source/libraries/kotlin-mp
  "${THORG_ROOT:?}"/source/libraries/kotlin-mp/format_code.sh

  ei2 cd "${THORG_KOTLIN_JVM_ROOT:?}"
  "${THORG_KOTLIN_JVM_ROOT:?}"/format_code.sh
}

main "${@}" || exit 1
