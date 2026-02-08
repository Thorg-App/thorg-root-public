# Which will check if the first argument is `--help` and display the function's
# documentation if it is. The documentation is expected to be in
# ${THORG_ROOT:?}/help/<function_name>.md file. It will then stop the
# script using interrupt.
th.if_help_display_doc_and_stop(){
  if [[ "${1}" == "--help" ]]; then
    gt_print_func_md_doc_arg1_helpDir_arg2_funcName "${THORG_ROOT:?}/help" "${FUNCNAME[1]}"

    # Stop further operation as this is help request.
    interrupt_quietly
  fi
}

th.example_using_help(){
  th.if_help_display_doc_and_stop "${1}"

  echo "This is the main part of function."
}
