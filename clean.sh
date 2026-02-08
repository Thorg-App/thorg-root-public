_echo_cleaning_message() {
  local library_name="$1"
  echo "--------------------------------------------------------------------------------"
  echo.green "cleaning=[${library_name}]"
}

main() {
  _echo_cleaning_message "kotlin-mp"
  execute_the_script_in_its_dir "${THORG_KOTLIN_MP_ROOT}/clean.sh"

  _echo_cleaning_message "maven local for our known patterns"
  eai2 thorg_dev.clear_maven_local_cache_for_our_patterns

  echo ""
  echo.green "DONE CLEANING THORG_ROOT. [THORG_ROOT/clean.sh](http://localhost:7567/notes/qppwhdivm1oslibmwy1bp0a)"
}

main "${@}" || exit 1
