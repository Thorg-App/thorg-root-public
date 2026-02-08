# thorg_dev.path.get_fullpath_with_env_variable_replacement()
#
# Description:
#   This function takes a file path as input, resolves the full path using `realpath`, and attempts to replace
#   the beginning of the path with environment variables like `THORG_ROOT` or `THORG_VAULT`, if the file is within
#   these directories. This is useful for abstracting hardcoded paths into environment variable references.
#
#   For example, if the input path is `/usr/local/workplace/thorg-root/shell/env/modules/git.sh` and `THORG_ROOT=/usr/local/workplace/thorg-root`,
#   the output would be `${THORG_ROOT:?}/source/file.sh`.
#
# Parameters:
#   $1 (required) - The file path or filename that needs to be processed. It must resolve to a real path using `realpath`.
#
# Example Usage:
#   Input: /home/user/thorg-root/source/file.sh
#   Environment: THORG_ROOT=/home/user/thorg-root
#   Output: ${THORG_ROOT:?}/source/file.sh
#
# Example Call:
#   thorg_dev.path.get_fullpath_with_env_variable_replacement "/path/to/file"
#
# Implementation:
thorg_dev.path.get_fullpath_with_env_variable_replacement(){
  install_if_missing realpath

  echo.func "${@}"

  fullPathORfileName="${1:?}"

  # Resolve the full path using realpath
  fullPathORfileName="$(realpath "${fullPathORfileName:?}")"

  echo.log "fullPathORfileName=$fullPathORfileName"

  # List of environment variables to check to swap the path out
  env_vars=("THORG_ROOT" "THORG_VAULT")

  # Iterate through the list of environment variables and check if the path starts with any
  for var_name in "${env_vars[@]}"; do
    dereferenced_var_name="${!var_name:-}"
    echo.debug "dereferenced_var_name=[${dereferenced_var_name}] (${var_name})"
    if [[ -n "$dereferenced_var_name" ]]; then
      var_value="$(realpath "${!var_name:-}")"
      if [[ -n "$var_value" && "${fullPathORfileName:?}" == "${var_value:?}"* ]]; then
        echo.log "${var_name}=${var_value}"
        echo.log "Replacing ${var_value} with ${var_name}"

        # Replace the matched portion of the path with the environment variable reference
        fullPathORfileName="\${${var_name:?}:?}${fullPathORfileName:${#var_value}}"
        break  # Exit the loop once a replacement is made
      fi
    fi
  done

  # Output the modified path or the original full path if no replacements were made
  echo "$fullPathORfileName"
}


