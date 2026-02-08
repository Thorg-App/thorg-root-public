include "${THORG_SERVER:?}"/shell/common/util.sh

# Registers a directory as a vault.
# If root.md does not exist, it will be created with a generated id.
main() {
  local vault_path
  vault_path="${1:?vault_path - Absolute path to the directory to register as a vault}"

  # -z: returns true when value is empty.
  if [[ -z "${vault_path:-}" ]]; then
    throw "[vault_path] argument is required."
  fi


  thorg_server.util.curl_post /vault/register \
    "{\"path\": \"${vault_path:?}\"}"
}

main "${@}" || exit 1
