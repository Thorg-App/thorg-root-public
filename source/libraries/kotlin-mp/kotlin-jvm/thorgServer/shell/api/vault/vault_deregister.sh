include "${THORG_SERVER:?}"/shell/common/util.sh

# De-registers a vault from the workspace.
# Removes the vault from the workspace configuration without deleting any files on disk.
main() {
  local vault_path
  vault_path="${1:?vault_path - Absolute path to the directory of the vault to de-register}"

  # -z: returns true when value is empty.
  if [[ -z "${vault_path:-}" ]]; then
    throw "[vault_path] argument is required."
  fi


  thorg_server.util.curl_post /vault/deregister \
    "{\"path\": \"${vault_path:?}\"}"
}

main "${@}" || exit 1
