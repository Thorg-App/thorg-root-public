# Which will check if the first argument is `--help` and display the function's
# documentation if it is. The documentation is expected to be in
# ${GT_BASH_ENV:?}/help/<function_name>.md file. It will then stop the
# script using interrupt.
gt.if_help_display_doc_and_stop(){
  if [[ "${1}" == "--help" ]]; then
    gt_print_func_md_doc "${FUNCNAME[1]}"

    # Stop further operation as this is help request.
    interrupt_quietly
  fi
}
export -f gt.if_help_display_doc_and_stop

gt.example_using_help(){
  gt.if_help_display_doc_and_stop "${1}"

  echo "This is the main part of function."
}
