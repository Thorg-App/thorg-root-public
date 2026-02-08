include "${THORG_SERVER:?}"/shell/common/util.sh

main() {
  thorg_server.util.curl_get /simple/throw_exception_on_coroutine
}

main "${@}" || exit 1
