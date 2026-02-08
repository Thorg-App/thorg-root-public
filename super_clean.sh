main() {
  # Firstly we will want to run the regular clean.
  eai2 "${THORG_ROOT:?}/clean.sh"

  # Then we will want to knock out .gradle folders recursively.
  eai2 "${THORG_ROOT:?}/shell/scripts/_remove_dot_gradle_folders_recursively.sh"

  # Finally we will want to remove the Maven local cache.
  eai2 "${THORG_ROOT:?}/shell/scripts/_remove_maven_local_cache_directory.sh"

  echo.green "Done with super_clean.sh. [THORG_ROOT/super_clean.sh](http://localhost:7567/notes/xbpaij89x536hf5y98f0iri)"
}

main "${@}" || exit 1
