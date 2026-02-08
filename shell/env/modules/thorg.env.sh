_thorg.env.print_env_variables.pretty_print_given_name_val(){
  local name_val="${1:?name_val}"

  # separate name from val delimited by '='
  local name
  local val
  name="${name_val%%=*}"
  val="${name_val#*=}"

  local out_msg
  out_msg="${name_val:?}"


  if [[ "${val}" == "true" ]]; then
    out_msg="${out_msg:?} 🟢"
  fi
  if [[ "${val}" == "false" ]]; then
    out_msg="${out_msg:?} 🔴"
  fi

  echo.cyan "${out_msg:?}"
}
export -f _thorg.env.print_env_variables.pretty_print_given_name_val

# Print environment variables that start with 'ASGARD_' or 'THORG_'
# and their values in CYAN color.
thorg.env.print_env_variables() {
  # Print out environment variables that start with 'ASGARD_' or 'THORG_'
  env | gnu_grep -E '^ASGARD_|^THORG_' | sort | while IFS= read -r var; do
    # Print the variable name and its value
    _thorg.env.print_env_variables.pretty_print_given_name_val "$var"
  done
}
export -f thorg.env.print_env_variables
