alias cd.thorg-root="cd $THORG_ROOT"


cd.announce() {
  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": changes to given directory and announces where you are."
    echo ""
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} /path/to/dir"
    return 1
  fi

  cd "$1" || return 1
  echo "You are now in directory: $PWD"
}
export -f cd.announce
