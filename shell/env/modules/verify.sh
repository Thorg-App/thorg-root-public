th.verify-cmd-is-installed-OR-exit(){
  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": No command name provided. Aborting."
    echo ""
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} cmake"
    exit 1
  fi

  # check that command is installed otherwise return 1
  if ! command -v "$1" &> /dev/null
  then
    echo -n "Command "
    print.red "$1"
    echo " is not installed. Aborting."
    exit 1
  fi
}
export -f th.verify-cmd-is-installed-OR-exit
