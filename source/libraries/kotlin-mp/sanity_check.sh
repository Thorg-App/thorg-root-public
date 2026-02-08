compile_with_retry() {
  # Try to compile first
  if ./compile.sh; then
    return 0
  fi

  # If compile fails, clean and retry (handles stale incremental compilation cache)
  echo "Compile failed. Cleaning and retrying..."
  ./gradlew clean
  ./compile.sh
}

_sanity_check_main_impl(){
    # Compile the libraries as sanity check.
    # We are changing directories makes sure we can run this script from any directory.
    cdi "${THORG_ROOT:?}/source/libraries/kotlin-mp/"
    eai2 compile_with_retry

    # Run the integration tests that performs updates on the index as sanity check.
    # Does not require to be in any specific directory.
    eai2 _thorg_dev.kotlin_mp.run_single_test "${THORG_ROOT:?}/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/noteUpdatesTest/integ/NoteUpdatesSanityCheckIntegTest.kt"
}



main() {
 eai2_capture_out _sanity_check_main_impl
}

main "${@}" || exit 1
