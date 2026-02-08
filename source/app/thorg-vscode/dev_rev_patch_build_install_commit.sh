main() {
  # Make sure we are clean to start out with.
  eai2 git.is_clean
  eai2 "${THORG_ROOT}/sanity_check.sh"
  
  # Increment the patch version.
  eai2 npm version patch
  eai2 git add .

  local new_version
  new_version="$(npm pkg get version | jq -r)"
  verify_pipe_status

  git commit -m "[Script] Incremented patch version during development VSCPlugin-Version=[${new_version:?}]" || {
    throw "Failed to commit changes. Please check if there are any changes to commit."
  }

  # Check that we are clean
  git.is_clean || throw "We aim to run this script when solely iterating on VSC changes without commiting other changes accidentally."

  eai2 ./build_install.sh
}

main "${@}" || exit 1
