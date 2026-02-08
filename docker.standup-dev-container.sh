main() {
  cdi ./.devcontainer

  ./docker-standup.sh "${@}"
}

main "${@}" || exit 1
