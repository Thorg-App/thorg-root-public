# A function that sets an environment variable only if it is currently empty.
# Usage:
#   env.set_env_var_if_empty VAR_NAME DEFAULT_VALUE
#
# WHY:
# - Reduces duplicate code for checking if vars are empty and then setting them.
# - Makes the code more maintainable and clearer.
#
# Example:
#   env.set_env_var_if_empty "_GT_EAI__HI" "${TRUE:?}"
#   env.set_env_var_if_empty "_GT_EAI__HI2" "${FALSE:?}"
#
env.set_env_var_if_empty() {
  local var_name="${1:?Environment variable name is required}"
  local default_value="${2:?Default value is required}"

  # If the variable is empty, set it to the default value
  if [[ -z "${!var_name:-}" ]]; then
    export "${var_name}"="${default_value}"
    # echo "Set environment variable: ${var_name}=${default_value}" >&2
  else
    :
    # echo "Environment variable is already set: ${var_name}=${!var_name}" >&2
  fi
}
export -f env.set_env_var_if_empty

export TRUE=0
export FALSE=1

export TRUE_STR="true"
export FALSE_STR="false"

if [[ -z "${GIT_REPOS:-}" ]]; then
  export GIT_REPOS="${HOME}/git_repos"
fi


