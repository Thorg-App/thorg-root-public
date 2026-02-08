#!/usr/bin/env bash
__enable_bash_strict_mode__


main() {
  cdi "${THORG_VAULT:?}"

  if is_in_docker; then
    cli.ask_yes_or_no "We are on docker and our docker is not going to have credentials to perform the following commands. Instead we ask that you run the following on your host machine and say YES once you ran it and saw [✅ FINISHED-SYNC: thorg-vault-private...] message. command to run: [${color_green:?}${THORG_ROOT:?}/shell/scripts/publish_external/_git_sync_thorg_vault.sh${color_reset:?}]." || {
      throw "Aborting. Please run the sync command on your host machine."
    }
  else
      eai2 git.is_clean
      eai2 git checkout master
      eai2 git pull origin master
      eai2 git.submodule.init_and_update_recursive
      eai2 git.are.same_commit "HEAD" "origin/master"
  fi
  echo.green "✅ FINISHED-SYNC: thorg-vault-private git repo with origin/master"
}

main "${@}"
