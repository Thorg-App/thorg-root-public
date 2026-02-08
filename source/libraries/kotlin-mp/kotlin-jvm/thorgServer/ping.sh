include "${THORG_SERVER:?}"/shell/common/util.sh

main() {
  thorg_server.util.curl_get /ping
}
main "${@}" || exit 1
