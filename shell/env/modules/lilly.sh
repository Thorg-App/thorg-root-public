
# created: 2025-11-13
lilly() {
  install_if_missing fzf

  {
    echo "lilly.thorg_root.sync_down - Sync down THORG_ROOT git repository from origin/master"
    echo "lilly.thorg_vault.sync_down - Sync down THORG_VAULT git repository from origin/master"
    echo "lilly.real_notes.save_add_all_commit_push - Save current notes in realnotes and push them to github"
    echo "lilly.real_notes.move_note_to_thorg_vault_with_images - Move a note from realnotes to thorg-vault-private along with its images."
    echo "thorg_vault.sync - Pulls latest remote changes for THORG_VAULT, merges, and pushes back to origin"
  }  | fzf | cut -d'-' -f1 > /tmp/.lilly_cmd_selected.$$

  source /tmp/.lilly_cmd_selected.$$
}
export -f lilly
alias lil=lilly

lilly.real_notes.move_note_to_thorg_vault_with_images(){
  ${THORG_ROOT:?}/shell/scripts/lilly/move_note_from_real_notes_to_thorg_vault_with_images.sh "${@}"
}

thorg_vault.sync(){
  # Validate environment
  if [[ -z "${THORG_VAULT:-}" ]]; then
    throw "THORG_VAULT is not set. Cannot proceed."
  fi

  if [[ ! -d "${THORG_VAULT:-}" ]]; then
    throw "Directory THORG_VAULT=[${THORG_VAULT}] does NOT exist."
  fi

  cdi "${THORG_VAULT:?}"

  # Ensure we're on master
  eai2 are_equal "$(git.current_branch)" master

  # Check for uncommitted changes and commit them
  if ! git.is_clean; then
    echo.bold "Committing local changes before sync..."
    eai2 git add .
    eai2 git commit -m "Saving notes at [$(date)]"
  fi

  # Pull and merge remote changes
  eai2 git pull origin master --rebase=false

  # Update submodules
  eai2 git submodule update --init --recursive

  # Push merged result
  eai2 git push origin master

  echo ""
  echo.green "✓ Synced THORG_VAULT at: [${THORG_VAULT:?}]"
}

lilly.real_notes.save_add_all_commit_push(){
  cdi "${LILLY_PRIVATE_VAULT:?}"
  eai2 are_equal "$(git.current_branch)" main
  eai2 git add .
  eai2 git commit -m "Saving notes at [$(date)]"
  eai2 git push origin main
  echo ""
  echo.green "Finished saving notes at [${LILLY_PRIVATE_VAULT:?}] and pushing them to origin."
}

lilly.thorg_vault.sync_down(){
  # -z: returns true when value is empty.
  if [[ -z "${THORG_VAULT:-}" ]]; then
    throw "THORG_VAULT is not set. Cannot proceed."
  fi
  if [[ ! -d "${THORG_VAULT:-}" ]]; then
  	echo "Directory THORG_VAULT=[${THORG_VAULT}] does NOT exists."
    return 1
  fi

  cdi "${THORG_VAULT:?}"
  if ! git.is_clean; then
    echo.bold "--------------------------------------------------------------------------------"
    echo.bold "${color_yellow:?}[${THORG_VAULT:?}] GIT repository is not clean."
    echo ""
    echo.bold "${color_yellow:?}Cannot perform safe sync down if you haven't committed your changes."
    echo.bold "--------------------------------------------------------------------------------"
    echo "[git status]:"
    git status
    echo ""
    echo ""
    echo "1) Remember to ask ChatGPT/Claude/LLM of choice they know GIT really well."
    echo "2) If you want to DISCARD your local changes you can run [git add . && git reset --hard]"
  fi

  eai2 git pull origin master
  eai2 git submodule update --init --recursive

  echo "✓ Synced down THORG_VAULT at: [${THORG_VAULT:?}]."
}

lilly.thorg_root.sync_down(){
  if [[ -z "${THORG_ROOT:-}" ]]; then
    throw "THORG_ROOT is not set. Cannot proceed."
  fi
  if [[ ! -d "${THORG_ROOT:-}" ]]; then
  	echo "Directory THORG_ROOT=[${THORG_ROOT}] does NOT exists."
    return 1
  fi
  cdi "${THORG_ROOT:?}"

  if ! git.is_clean; then
    echo.bold "--------------------------------------------------------------------------------"
    echo.bold "${color_yellow:?}[${THORG_ROOT:?}] GIT repository is not clean."
    echo ""
    echo.bold "${color_yellow:?}Cannot perform safe sync down if you haven't committed your changes."
    echo.bold "--------------------------------------------------------------------------------"

    echo "[git status]:"
    git status

    echo ""
    echo "1) Remember to ask ChatGPT/Claude/LLM of choice they know GIT really well."
    echo "2) If you want to DISCARD your local changes you can run [git add . && git reset --hard]"
  fi

  if ! git rev-parse master origin/master; then
    echo "[git rev-parse master origin/master] return non-zero means: [master] and [origin/master] do not point to the same commit. Maybe you need to run [lilly.thorg_root.sync_up_only_notes] first?"
  fi

  eai2 git pull origin master
  eai2 git submodule update --init --recursive

  # Temporary remove after a couple of weeks. this is to make it smooth for Lillian
  # to pull down repo after submodule change.
  eai2 rm -rf ${THORG_ROOT}/submodules/lucene


  echo "✓ Synced down THORG_ROOT at: [${THORG_ROOT:?}], sourcing..."
  source ${THORG_ROOT:?}/source_me.sh
  echo "✓ Sourced THORG_ROOT at: [${THORG_ROOT:?}]"
}


# Note Lillian has the following environment set [export _IS_LILLY=0]
if [[ "${_IS_LILLY:-}" == 0 ]]; then
  export LILLY_PRIVATE_VAULT=$HOME/Documents/realnotesworkspace/realnotes

  gs(){
    git status
  }

  gl(){
    git log --graph --abbrev-commit --decorate --date=relative --format=format:'%C(bold blue)%h%C(reset) - %C(bold green)(%ar)%C(reset) %C(white)%s%C(reset) %C(dim white)- %an%C(reset)%C(bold yellow)%d%C(reset)' --all --color
  }

  glh(){
    gl | head -n 15
  }
fi