include "${THORG_SERVER:?}"/shell/common/util.sh

main() {
  thorg_server.util.curl_get /simple/throw_exception_on_same_thread
}

main "${@}" || exit 1
