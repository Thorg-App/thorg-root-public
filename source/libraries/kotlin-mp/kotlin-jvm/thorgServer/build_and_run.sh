main() {
  eai2 ./build.sh

  eai2 ./run.sh
}

main "${@}" || exit 1
