
## Path constants:
export THIRD_PARTY_BUILD_SCRIPTS_DIR="$THORG_ROOT/third-party-repos/build_scripts"
## --------------------------------------------------------------------------------

export color_red=$(tput setaf 1)
export color_green=$(tput setaf 2)
export color_yellow=$(tput setaf 3)
export color_blue=$(tput setaf 4)
export color_reset=$(tput sgr0)

echo_red(){
  echo "${color_red}${*}${color_reset}"
}
export -f echo_red

echo_green(){
  echo "${color_green}${*}${color_reset}"
}
export -f echo_red

echo_yellow(){
  echo "${color_yellow}${*}${color_reset}"
}
export -f echo_yellow

verify_env_var_set(){
  local env_var_name="$1"
  local env_var_value="${!env_var_name}"
  if [[ -z "${env_var_value}" ]]; then
    echo_red "${env_var_name} is not set. $(function_chain)"
    exit 1
  fi
}
export -f verify_env_var_set

verify_file_exists(){
  if [[ -z "${1}" ]]; then
    echo -n "${FUNCNAME[0]}"
    echo ": requires first argument to be the filename/filepath to check existence of. $(function_chain)"
    echo ""
    echo "NO-OP. Example call:"
    echo "${FUNCNAME[0]} /path/to/file"
    exit 1
  fi

  if [[ ! -f "${1}" ]]
  then
  	echo "File ${1} does NOT exists. $(function_chain)"
    exit 1
  fi
}
export -f verify_file_exists

verify_dir_exists(){
  if [[ -z "${1}" ]]; then
    echo -n "${FUNCNAME[0]}"
    echo ": requires first argument to be the directory to check existence of. $(function_chain)"
    echo ""
    echo "NO-OP. Example call:"
    echo "${FUNCNAME[0]} /path/to/dir"
    exit 1
  fi

  if [[ ! -d "${1}" ]]
  then
  	echo "Directory ${1} does NOT exists. $(function_chain)"
    exit 1
  fi
}
export -f verify_dir_exists

# Outputs: the function chain that led to the current function call.
function_chain() {
  local counter=2
  local functionChain="${FUNCNAME[1]}"
  until [[ -z "${FUNCNAME[$counter]}" ]]; do
    functionChain=$(echo "${FUNCNAME[$counter]}:${BASH_LINENO[$((counter - 1))]}-->$functionChain")
    let counter+=1
  done

  echo "(${functionChain})"
}
export -f function_chain

#region Start/End functions

_start_of_private_function(){
  echo "   Start of private function: ${FUNCNAME[1]}"
}
export -f _start_of_private_function

_start_of_function(){
  echo "   Start of function: ${FUNCNAME[1]}"
  echo "    Current directory: $(pwd)"
}
export -f _start_of_function

_end_of_function(){
  echo "   End of function: ${FUNCNAME[1]}"
  echo ""
}
export -f _end_of_function

#endregion

clean_dir_if_CLEAN_BUILD_is_true(){
  if [[ -z "${1}" ]]; then
    echo "${FUNCNAME[0]}"
    echo ": requires first argument to be the directory to clean. $(function_chain)"
    echo ""
    echo "NO-OP. Example call:"
    echo "${FUNCNAME[0]} /path/to/dir"
    return 1
  fi


  if [[ "${CLEAN_BUILD}" == "true" ]]; then
    echo_yellow "Cleaning build directory: ${1}"
    rm -rf "${1}"
  else
    echo "CLEAN_BUILD is not set to true. Skipping cleaning of build directory: ${1}"
  fi
}

cd_announce() {
  if [[ -z "${1}" ]]; then
    echo "${FUNCNAME[0]}"
    echo ": changes to given directory and announces where you are."
    echo ""
    echo "NO-OP. Example call:"
    echo "${FUNCNAME[0]} /path/to/dir"
    exit 1
  fi

  cd "$1" || exit 1
  echo "You are now in directory: $PWD"
}
export -f cd_announce

get_command_path(){
  if [[ -z "${1}" ]]; then
    echo "${FUNCNAME[0]}"
    echo ": requires first argument to be the command to get the path of. $(function_chain)"
    echo ""
    echo "NO-OP. Example call:"
    echo "${FUNCNAME[0]} command"
    exit 1
  fi

  local command_path="$(brew --prefix $1)"

  if [[ -z "${command_path}" ]]; then
    echo_red "Could not find command path for command: $1"
    exit 1
  fi

  echo "${command_path}"
}
export -f get_command_path

#--------------------------------------------------------------------------------
# Last line of file sourced marker:
export THIRD_PARTY_BUILD_SCRIPTS_COMMON_SOURCED=true


