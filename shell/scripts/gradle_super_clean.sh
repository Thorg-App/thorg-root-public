# Run inside a gradle project directory to clear local gradle cache and kill gradle daemon.
# Empirically, this sometimes solves issues that just clearing the cache does not.
# Note that restarting the gradle daemon can take up to 30 seconds the next time you run a gradle command,
# and rebuilding the cache can take several minutes.

_clear_gradle_folder_in_HOME_dir() {
  echo.green "Clearing local gradle folder"
  rm -rf "$HOME"/.gradle/
}

_kill_gradle_daemon() {
  echo.green "Killing gradle daemon"
  ./gradlew --stop
}

_is_dir_missing_gradlew() {
  if [ ! -f "gradlew" ]; then
    return $TRUE
  else
    return $FALSE
  fi
}

gradle_super_clean() {
  _is_dir_missing_gradlew && {
    echo.red "This script will only work when run from a gradle project directory containing gradlew. Aborting"
    return $FALSE
  }

  local PRE_CLEAN_WARNING="This script will clear entire local gradle folder and kill gradle daemon. Expect next gradle command to take several minutes longer than usual, potentially more depending on network speeds. Use only when cleaning your gradle project and clearing cache are unsuccessful. Continue?"
  cli.ask_yes_no "$PRE_CLEAN_WARNING" || return 1

  eai2 _clear_gradle_folder_in_HOME_dir
  eai2 "${THORG_ROOT:?}"/shell/scripts/_remove_dot_gradle_folders_recursively.sh
  eai2 _kill_gradle_daemon
}

gradle_super_clean
