android.check_android_env_set_or_abort() {
  if [[ -z "${ANDROID_HOME}" ]]; then
    echo.red "ANDROID_HOME is not set. Please set ANDROID_HOME to the location of your Android SDK."
    return 1
  fi
}
export -f android.check_android_env_set_or_abort

android.check_android_env_set_or_log_to_console() {
    if [[ -z "${ANDROID_HOME}" ]]; then
      echo.red "ANDROID_HOME is not set. Please set ANDROID_HOME to the location of your Android SDK."
    fi
}

android.find_default_emulator_or_abort() {
  android.check_android_env_set_or_abort || return 1
  EMULATOR_NAME=$($ANDROID_HOME/emulator/emulator -list-avds | head -n 1)
  if [[ -z "${EMULATOR_NAME}" ]]; then
    echo.red "No emulator found. Please create an emulator and try again."
    return 1
  else
    echo.green "Found emulator: $EMULATOR_NAME"
  fi
}
export -f android.find_default_emulator_or_abort

android.wait_for_adb_device_ready() {
    adb wait-for-device
    # adb wait-for-device checks for when the device is booted.
    # But there is some delay after booting until when the device is ready
    # to accept some adb commands. Empirically, 10 seconds is very safe.
    sleep 10
}
export -f android.wait_for_adb_device_ready

android.launch_default_emulator_and_wait_for_boot() {
  android.find_default_emulator_or_abort || return 1
  "$ANDROID_HOME/emulator/emulator" -avd $EMULATOR_NAME -no-snapshot-load > /dev/null &
  android.wait_for_adb_device_ready
}
export -f android.launch_default_emulator_and_wait_for_boot

android.launch_chosen_emulator_and_wait_for_boot() {
  if [[ -z "${1}" ]]; then
    echo.red "No emulator name provided. Aborting."
    return 1
  fi
  "$ANDROID_HOME/emulator/emulator" -avd "${1}" -no-snapshot-load > /dev/null &
  android.wait_for_adb_device_ready
}
export -f android.launch_chosen_emulator_and_wait_for_boot

android.check_android_env_set_or_log_to_console

android.confirm_adb_device_connected_or_abort() {
    if adb devices | grep -qE '^[a-zA-Z0-9]'; then
      return 0
    else
      echo.red "No ADB devices connected"
      return 1
    fi
}
export -f android.confirm_adb_device_connected_or_abort
