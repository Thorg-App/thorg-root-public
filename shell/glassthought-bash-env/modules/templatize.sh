
_templatize_relaxed_shell_syntax(){
  echo.func "${@}"
  if [[ -n "${2}" ]]; then
    throw "This function accepts only 1 argument as template file."
  fi
  
  gt.if_help_display_doc_and_stop "${1}"

  install_if_missing gettext

  local template_file="${1:?first argument should be path to template file.}"
  # [Is Readable Check In Bash](http://www.glassthought.com/notes/brv2jdq3uhm48z1pev1qyuo)
  [[ -r "${template_file:?}" ]] || throw "file=[${template_file:?}] is not readable."

  envsubst < "${template_file:?}"
}
export -f _templatize_relaxed_shell_syntax

# Takes the template file as first argument, templatize_relaxed_shell_syntaxs it and sources it as shell.
templatize_relaxed_shell_syntax.source_as_shell(){
  local template_file="${1:?template_file}"

  # shellcheck disable=SC1090
  source <(_templatize_relaxed_shell_syntax "${template_file:?}")
}
export -f templatize_relaxed_shell_syntax.source_as_shell

# Refer to ./help/templatize_relaxed_shell_syntax.md
templatize_relaxed_shell_syntax(){
  echo.func "${@}"

  local template_file="${1:?template_file}"

  # [Is Readable Check In Bash](http://www.glassthought.com/notes/brv2jdq3uhm48z1pev1qyuo)
  [[ -r "${template_file:?}" ]] || throw "file=[${template_file:?}] is not readable."

  # Optional second argument is the destination file, which will be safely created
  # if it does not already exists
  local optional_dst_file="${2}"

  if [[ -n "${optional_dst_file}" ]]; then
    [[ -f "${optional_dst_file:?}" ]] && throw "Destination File already exists ${optional_dst_file:?}"

    mkdir_if_does_not_exist "$(dirname "${optional_dst_file:?}")"

    _templatize_relaxed_shell_syntax "${template_file:?}" > "${optional_dst_file:?}"
  else
    _templatize_relaxed_shell_syntax "${template_file:?}"
  fi
}
export -f templatize_relaxed_shell_syntax