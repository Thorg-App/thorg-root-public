mkdir_if_does_not_exist(){
  local dir_arg1="$1"

  if [[ ! -d "${dir_arg1:?}" ]]; then
    mkdir -p "${dir_arg1}"
  fi
}
export -f mkdir_if_does_not_exist

files.verify_exists(){
  local file_arg1="${1}"
  verify_not_empty "${file_arg1}" "files.verify_exists: Missing file path argument."

  files.exists "${file_arg1}" || throw "File [${file_arg1}] does NOT exists."
}
export -f files.verify_exists

# Aligns with java file behavior where directory or files existence gives
# TRUE for file existence.
files.exists(){
  local file="${1}"
  verify_not_empty "${file}" "file"

  readonly file

  [[ -f "${file:?}" ]] && return "${TRUE:?}"
  [[ -d "${file:?}" ]] && return "${TRUE:?}"

  return "${FALSE:?}"
}
export -f files.exists
