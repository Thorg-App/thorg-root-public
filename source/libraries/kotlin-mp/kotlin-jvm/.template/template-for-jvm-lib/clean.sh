main() {
  source "${THORG_KOTLIN_JVM_ROOT:?}"/_set_java_version_source_me.sh

  ./gradlew clean
}

main "${@}" || exit 1
