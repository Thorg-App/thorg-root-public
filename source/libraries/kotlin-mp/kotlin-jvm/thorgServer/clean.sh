main() {
  java.verify_version_is ${THORG_DEFAULT_JAVA_VERSION:?}

  ./gradlew clean
}

main "${@}" || exit 1
