#!/usr/bin/env bash

# Copies Kotlin/JS build artifacts from Kotlin Multiplatform build output
# to the VSCode extension's kotlin-libs directory.
#
# This script now delegates to the Gradle task 'copyKotlinJsLibsToVsc' for
# cross-platform compatibility (especially Windows).
#
# @AnchorPoint("anchor_point.2ffo0uhfpjad7APjQQivEFNl")
main() {
  # Delegate to Gradle task which handles:
  # - Compilation via compile-js-only
  # - Copying package.json and kotlin/ directory for thorgCoreShared and thorgCoreNodeJS
  # - Clean state (removes destination before copying)
  # - Error handling (fails if source doesn't exist)
  cdi "${THORG_KOTLIN_MP_ROOT:?}"
  eai2 ./gradlew copyKotlinJsLibsToVsc

  return 0
}

main "${@}"
