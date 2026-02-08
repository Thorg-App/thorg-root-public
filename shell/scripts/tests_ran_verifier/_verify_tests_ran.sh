#!/usr/bin/env bash


# Verifies that all desired test markers have been added.
#
# Refer to ${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/README.md for details.
main() {
  [[ -z "${THORG_ROOT}" ]] && throw "THORG_ROOT is not defined"

  cdi "${THORG_KOTLIN_MP_ROOT:?}"
  eai2 ./gradlew verifySelectedKotlinMpProjectsTestsRan

  # All markers exist; print success confirmation.
  echo.log "All test run markers verified."
}

main "${@}" || exit 1
