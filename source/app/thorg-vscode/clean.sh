main() {
  # Full clean using Gradle (handles TypeScript + Kotlin artifacts)
  eai2 npm run gradle -- cleanAll
  return 0
}
main "${@}" || exit 1
