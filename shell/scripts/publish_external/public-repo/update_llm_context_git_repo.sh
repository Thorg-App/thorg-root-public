#!/usr/bin/env bash
# __enable_bash_strict_mode__

REPO_LOCAL_PATH="${THORG_ROOT:?}/.tmp/thorg-public-notes-context-for-llm"
REPO_GIT_URL="git@github.com:Thorg-App/thorg-public-notes-context-for-llm.git"

main() {
  if [[ ! -d "${REPO_LOCAL_PATH}" ]]; then
  	eai2 git clone "${REPO_GIT_URL}" "${REPO_LOCAL_PATH}"
  fi
  cdi "${REPO_LOCAL_PATH}"
  git checkout main
  git pull origin main
  eai2 git.are.same_commit "main" "origin/main"

  thorg_dev.vault.roll_up_notes_context_for_llm.kt

  eai2 git add .
  if ! git.is_clean; then
    eai2 git commit -m "Update LLM context notes $(date -u +'%Y-%m-%dT%H:%M:%SZ')"
    eai2 git push origin main
  fi
}

main "${@}"
