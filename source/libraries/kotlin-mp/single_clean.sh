single_clean_main(){
  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": Cleans a single project."
    echo ""
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} thorgGit"
    return 1
  fi

  ./gradlew "${1:?}:clean" && echo "Success: Cleaned ${1}"
}

single_clean_main ${1}

