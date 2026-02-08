main() {
  curl --request POST --url "http://localhost:${THORG_SERVER_PORT:?}/admin/shutdown" \
    --header "Content-Type: application/json" \
    --data '{"areYouSureOfShutdown":true}'
}

main "${@}" || exit 1
