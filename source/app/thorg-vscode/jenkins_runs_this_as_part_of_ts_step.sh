#!/usr/bin/env bash
# __enable_bash_strict_mode__

main() {
  # We will perform the build and test at this stage.
  # The packaging testing will be done in release.
  cdi "${THORG_VSCODE_ROOT:?}"
  
  # Stop any existing Gradle daemon to avoid stale lock contention (common in CI)
  ./gradlew --stop 2>/dev/null || true

  eai2 ./build.sh
  eai2 npm run test_WithoutVSC_WithoutLoad
}

main "${@}"
