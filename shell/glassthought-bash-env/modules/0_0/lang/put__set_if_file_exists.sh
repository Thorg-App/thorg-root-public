# Puts the file path in the external variable if the file exists, otherwise leaves it unchanged.
# Arguments:
#   $1 - Name of the external variable to set.
#   $2 - File path to check existence for.
put__set_if_file_exists(){
    local -n _ext_variable="${1:?name of external variable}"
    local file_path="${2:?file path to check existence for}"

    if [[ -f "${file_path:?}" ]]; then
      _ext_variable="${file_path:?}"
    fi
}
export -f put__set_if_file_exists