main() {
  # Thin wrapper calling local gradle task to copy thorg server JAR.
  # See copyServerJarToVsc task in build.gradle.kts for full documentation.
  ./gradlew copyServerJarToVsc

  return 0
}

main "${@}" || exit 1
