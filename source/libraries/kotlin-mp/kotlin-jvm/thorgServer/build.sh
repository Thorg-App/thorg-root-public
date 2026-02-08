main() {
  java.verify_version_is ${THORG_DEFAULT_JAVA_VERSION:?}

  eai2 ./gradlew build
}

main "${@}" || exit 1
