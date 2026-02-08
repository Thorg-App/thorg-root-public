#!/usr/bin/env bash
# __enable_bash_strict_mode__

include ${THORG_ROOT:?}/shell/scripts/publish_external/common/env_variables.sh

main() {
  vintrin_env_required

  DATE_NOW="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"


  local parent="$HOME/thorg_publish"
  mkdir -p "${parent:?}"

  # Make sure repo exists locally.
  local public_notes="${parent:?}/thorg-public-notes"
  if [[ ! -d "${public_notes}" ]]; then
    echo.yellow "[${public_notes:?}] is not found. Will attempt to clone..."
    eai2 git clone git@github.com:Thorg-App/thorg-public-notes.git "${public_notes:?}"
  fi

  # Make sure we are clean, on the right branch and up to date with origin.
  cdi "${public_notes:?}"
  ei2 git.is_clean
  [[ "$(git.current_branch)" == "master" ]] || throw "Current branch is not master."
  eai2 git pull origin master
  ei2 git.commits.are_contents_same master origin/master

  # Let's sanity check prior to copying
  local number_of_files
  number_of_files=$(ls "${VAULT_FOR_EXTERNAL_PUBLISH:?}" | rg ".md$" | wc -l)
  verify_pipe_status
  if [[ "$number_of_files" -lt "${MIN_EXPECTED_MD_FILES_IN_EXTERNAL_VAULT:?}" ]]; then
    throw "There were [$number_of_files] in [${VAULT_FOR_EXTERNAL_PUBLISH:?}] while we expected to have at least [${MIN_EXPECTED_MD_FILES_IN_EXTERNAL_VAULT:?}]"
  fi

  # Now let's get to copying. First we will clean out the destination.
  cd "${public_notes:?}" || throw "Could not cd to [${public_notes:?}]"
  eai2 rm -rf assets
  # Remove everything but the README
  ls | rg -v README.md$ | rmmhard

  # Then we will copy
  cp -r "${VAULT_FOR_EXTERNAL_PUBLISH:?}"/* "${public_notes:?}"/ || {
    throw "Failed to copy contents from [${VAULT_FOR_EXTERNAL_PUBLISH:?}] to [${public_notes:?}]"
  }

  git add .
  if git.is_clean; then
    echo.green "Nothing to commit no changes."
  else
    eai2 git commit -m "Public notes updated on [${DATE_NOW:?}]"
    eai2 git push origin master
  fi

  echo.green "DONE"
}

main "${@}"
