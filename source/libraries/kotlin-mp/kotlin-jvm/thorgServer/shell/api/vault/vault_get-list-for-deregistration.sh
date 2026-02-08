include "${THORG_SERVER:?}"/shell/common/util.sh

# Returns vaults ordered by likelihood for de-registration.
# Vaults least recently used appear first (most likely candidates for de-registration).
main() {
  thorg_server.util.curl_get /vault/get-list-for-deregistration
}

main "${@}" || exit 1
