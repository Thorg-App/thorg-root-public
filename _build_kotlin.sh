main() {
  # [In $THORG_ROOT/build.sh Why Are We Calling kotlin-mp/build.sh Explicitly](http://localhost:7567/notes/on12m3n4mcypz9fzuk4leai)
  execute_the_script_in_its_dir "${THORG_ROOT}/source/libraries/kotlin-mp/build.sh"

  # JVM should now be built as part of kotlin-mp. 2025-06 commenting this out but we
  # should later remove this.
  #  execute_the_script_in_its_dir "${THORG_KOTLIN_JVM_ROOT:?}/build.sh"

  echo ""
  echo.green "DONE BUILDING THORG_ROOT kotlin build"
}

main "${@}" || exit 1
