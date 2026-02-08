include "${THORG_SERVER:?}"/shell/common/util.sh

main() {
  thorg_server.util.curl_get /simple/obj | jq
}

main "${@}" || exit 1
