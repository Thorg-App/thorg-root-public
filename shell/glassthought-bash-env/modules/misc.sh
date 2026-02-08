

catmd(){
  local mdfile="${1:?First argument should be the markdown file to cat.}"

  if [[ ! -f "${mdfile}" ]]
  then
  	echo "File ${mdfile} does NOT exists."
  	return 1
  fi

  brew_install_if_missing bat
  if command -v glow &> /dev/null; then
    bat "${mdfile:?}"
    return 0
  fi

  brew_install_if_missing glow
  if command -v glow &> /dev/null; then
    glow "${mdfile:?}"
    return 0
  fi



  cat "${mdfile:?}"
}
export -f catmd





gt.say(){
  if [[ "${GT_SAY_ENABLED}" -ne "${TRUE:?}" ]]; then
    echo "GT_SAY_ENABLED is NOT set. Would have said: $*"

    return 1
  fi

  shell.is_command_defined say || {
    echo "Command 'say' is NOT defined. Would have said: $*"

    return 1
  }

  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": Uses the 'say' command to speak the given text."
    echo ""
    echo "If you want to turn off this to act as NO-OP set 'export GT_SAY_ENABLED=' in your environment."
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} build succeeded"

    return 1
  fi

  echo.log "Voicing out: $*"
  say "$@"
}
export -f gt.say



# Helper method to execute the script in its directory.
# Helpful when script expects to be run in its directory.
execute_the_script_in_its_dir(){
  echo.func "${@}"

  local script_to_execute="${1}"
  shift
  [[ -f "${script_to_execute:?}" ]] || throw "File was not found at [${script_to_execute:?}]"

  local script_dir
  script_dir=$(dirname "${script_to_execute:?}")

  pushd "${script_dir:?}" || throw "Could not pushd to ${script_dir:?}"

  "${script_to_execute:?}" "${*}" || {
    throw "Could not execute ${script_to_execute:?} successfully."
  }

  popd || throw "Could not popd from ${script_dir:?}"
}
export -f execute_the_script_in_its_dir

