#!/usr/bin/env bash
__enable_bash_strict_mode__

# Publishes the already-built VSIX to VS Code Marketplace.
# Requires VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN environment variable.
#
# Usage: publish_externally_to_vsc_marketplace.sh <vsix_file>
#
# @AnchorPoint("anchor_point.VSC_MARKETPLACE_PUBLISH.E")
main() {
  local vsix_file="${1:?vsix_file is required}"
  files.verify_exists "${vsix_file:?}"

  if [[ -z "${VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN:-}" ]]; then
    throw "VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN environment variable is required"
  fi

  # vsce expects VSCE_PAT environment variable for authentication
  export VSCE_PAT="${VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN}"

  cdi "${THORG_VSCODE_ROOT:?}"

  # Use --packagePath to publish exact pre-built VSIX (no rebuild)
  # Use same flags as vscePackageArgs in build.gradle.kts for consistency
  eai2 vsce publish --packagePath "${vsix_file:?}" --allow-missing-repository --allow-star-activation --no-dependencies

  # Verify published version matches local version
  local local_version="$(cat package.json | jq .version -r)"
  local published_version="$(vsce show thorgapp.thorg-vscode --json | jq '.versions[0].version' -r)"

  if ! are_equal "${local_version}" "${published_version}"; then
    echo.yellow "WARNING: Published version [${published_version}] does not match local version [${local_version}]. This may indicate publishing delay or failure."
  fi
}

main "${@}"
