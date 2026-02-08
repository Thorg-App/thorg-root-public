# This clean will include cleaning out the write locks from the server.
#
# [Potential Bug Index Write Lock Left over after Abrupt Stop](thorg://notes/xhjgzqe4aw308grujrydpaw/)
main() {
  rm -rf "${HOME:?}/.thorg/var"
}

main "${@}" || exit 1
