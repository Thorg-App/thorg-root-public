#!/usr/bin/env bash
# __enable_bash_strict_mode__

_pre_start_checks(){
  ei2 git.verify.clean_on_default_and_synced_with_origin "${THORG_ROOT:?}"
  ei2 git.verify.clean_on_default_and_synced_with_origin "${THORG_VAULT:?}"

  cli.ask_yes_or_no "Per [Release Process](thorg://notes/1lueogx4xatx5wdnual5e6h) have you checked that [thorg-ci - Jenkins](https://jenkins.thorg.app/job/thorg-ci/) has finished building off of master?" || {
    throw "Please check thorg-ci - Jenkins before releasing to public."
  }

  if [[ "$(git.current_branch)" != "master" ]]; then
      throw "You must be on 'master' branch to release to public. Current branch: '$(git.current_branch)'"
  fi

  eai2 git.are.same_commit master origin/master

  if [[ -z "${VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN:-}" ]]; then
    throw "VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN environment variable is required for marketplace publishing"
  fi
}

main_impl(){
  # For notes_thorg_app.full_publish_of_external_hierarchy
  vintrin_env_required

  # --------------------------------------------------------------------------------
  # Rev Versions.
  # Rev the version of server
  cdi "${THORG_KOTLIN_MP_ROOT}/kotlin-jvm/thorgServer"
  eai2 ${THORG_KOTLIN_MP_ROOT}/kotlin-jvm/thorgServer/version_bump.sh patch
  # Rev the version of vsix, so that when we build the VSIX has the new version ready to go.
  cdi "${THORG_VSCODE_ROOT}"
  eai2 npm version minor

  # Perform the release
  cdi "${THORG_ROOT}"
  eai2 ./release_light.sh
  cdi "${THORG_VSCODE_ROOT}"
  eai2 ./build.sh

  # --------------------------------------------------------------------------------
  # VERIFY VSIX FILE EXISTS
  cdi "${THORG_VSCODE_ROOT}"
  local version="$(cat package.json | jq .version -r)"
  local vsix_basename="thorg-vscode-${version:?}.vsix"
  local vsix_file="${THORG_VSCODE_ROOT}/${vsix_basename:?}"
  files.verify_exists "${vsix_file:?}"

  # --------------------------------------------------------------------------------
  # GIT PUSH
  # Push the version bump commit to a new branch on origin. If we try to push
  # to origin/master there is a high chance of conflict due to parallel work.
  cdi "${THORG_ROOT}"
  branch="release_${version:?}"
  eai2 git checkout -b "${branch:?}"
  eai2 git add .
  eai2 git commit -m "[MINOR_VERSION_BUMP_IN_VSIX] Bump the version to [${version:?}]."
  eai2 git push origin "${branch:?}"

  # --------------------------------------------------------------------------------
  # VS CODE MARKETPLACE PUBLISH
  eai2 "${THORG_VSCODE_ROOT:?}/publish_externally_to_vsc_marketplace.sh" "${vsix_file:?}"

  # --------------------------------------------------------------------------------
  # SNAPSHOT SOURCE TO PUBLIC REPOSITORY
  eai2 ./snapshot_source_to_public.sh

  eai2 notes_thorg_app.full_publish_of_external_hierarchy

  echo.green "Released to VS Code Marketplace: version=[${version}], url=[https://marketplace.visualstudio.com/items?itemName=thorgapp.thorg-vscode]"
}

# [Release Process](thorg://notes/1lueogx4xatx5wdnual5e6h)
#
# @AnchorPoint("anchor_point.cfgB8j9PqObyw41KyMmDB5l6.E")
main() {
  _pre_start_checks

  main_impl
}

main "${@}"
