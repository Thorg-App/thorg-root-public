# Script to clean out the verifier data. This should run at beginning of release process.
#
# Refer to ${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/README.md
main() {
  cdi "${THORG_KOTLIN_MP_ROOT:?}"
  eai2 ./gradlew cleanTestRunMarkers
}

main "${@}" || exit 1
