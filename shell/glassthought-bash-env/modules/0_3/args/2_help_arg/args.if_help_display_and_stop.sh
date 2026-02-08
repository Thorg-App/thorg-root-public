# If --help is among the arguments, display help and stop execution.
#
# This is mean to be used in conjunction with a help.md file located
# in the same directory as the script that calls this function.
#
# When using for sourced functions create a separate directory
# for each sourced function with its own help.md file.
args.if_help_display_and_stop(){
  # Only trigger if there's exactly one argument and it's --help
  if [[ $# -eq 1 && "$1" == "--help" ]]; then
    local script_dir
    local calling_function="${FUNCNAME[1]}"  # Gets the calling function name

    local script_path="${BASH_SOURCE[1]}"
    script_dir="$(cd "$(dirname "$script_path")" && pwd)"

    local help_file="${script_dir:?}/help.md"
    if [[ ! -f "${help_file:?}" ]]; then
      throw "HELP was requested but help.md file was not found at [${help_file:?}]"
    fi
    catmd "${help_file:?}"

    echo.dim "HELP request for [${calling_function:?}] displayed per [--help] argument request. Stopping." >&2
    interrupt_quietly
  fi
}
export -f args.if_help_display_and_stop

gt.example_using_help_v2(){
  args.if_help_display_and_stop "${@}"

  echo "This is the main part of function."
}