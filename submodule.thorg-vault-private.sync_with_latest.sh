# This is developer productivity script to sync the thorg-vault-private submodule
# with the latest changes from the remote repository. It is advised to run this script
# prior to doing refactoring of classes that have documentation attached to them
# so that the documentation is properly updated.
main() {
  ei2 cd "${THORG_ROOT:?}"/dendron_notes/thorg-vault

  ei2 git.is_clean

  ei2 git checkout master

  ei2 git pull origin master

  # Sync submodules while we are in thorg-vault repo to synchronize the
  # assets/mindmap submodule.
  ei2 git.submodule.init_and_update_recursive
}

main "${@}" || exit 1
