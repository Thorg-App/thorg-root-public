main() {
  thorg.env.print_env_variables

  # Set Chrome environment for JS browser tests (Karma)
  source ./_set_chrome_env_for_js_tests.sh || throw "Chrome/Chromium not found for JS tests"

  # Build triggers allTest
  eai2_capture_out ./gradlew build --parallel
}

main "${@}" || exit 1
