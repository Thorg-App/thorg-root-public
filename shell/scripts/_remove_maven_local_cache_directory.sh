main() {
  # Stale maven cache was at one point  a cause of failing IOS build on Nickolay's machine,
  # while the build was working on Jon's machine. Hence, this is very good candidate to
  # keep as part of deep cleaning scripts.

  eai2 rm -rf "${HOME:?}"/.m2/repository
}

main "${@}" || exit 1
