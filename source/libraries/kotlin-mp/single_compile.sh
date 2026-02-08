single_compile_MAIN(){
  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": Compiles a single project (currently just for JVM)."
    echo ""
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} thorgGit"
    return 1
  fi

  ./gradlew "${1:?}:compileKotlinJvm" "${1:?}:compileTestKotlinJvm" "${1:?}:compileKotlinIosArm64" && echo "Success: Compiled ${1}"
}

single_compile_MAIN ${1}

