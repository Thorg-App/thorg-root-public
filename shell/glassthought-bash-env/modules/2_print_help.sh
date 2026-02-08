# ⚠️ Deprecated use [args.if_help_display_and_stop] pattern instead. ⚠️
gt_print_func_md_doc_arg1_helpDir_arg2_funcName(){
  brew_install_if_missing mdcat

  local helpDir="${1:?}"
  local func_name="${2:?}"
  local file="${helpDir:?}/${func_name:?}.md"

  [[ -f "${file:?}" ]] || throw "File does not exist: ${file:?}"

  echo_bold "Documentation for function: ${func_name:?}:"
  echo ""
  mdcat "${file:?}"
}
export -f gt_print_func_md_doc_arg1_helpDir_arg2_funcName

# ⚠️ Deprecated use [args.if_help_display_and_stop] pattern instead. ⚠️
gt_print_func_md_doc(){
  gt_print_func_md_doc_arg1_helpDir_arg2_funcName "${GT_BASH_ENV:?}/help" "${1:?}"
}
export -f gt_print_func_md_doc
