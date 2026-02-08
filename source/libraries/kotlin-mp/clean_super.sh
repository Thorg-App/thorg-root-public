mainImpl(){
  # Should be part of thorg environment.
  #
  # This file is added for discoverability of the command.
  gradle.super-clean || return 1
}

main() {
  mainImpl

  if [ "$?" -eq 0 ]; then
    asgard.say "Super Clean was successful."
  else
    asgard.say "Super Clean failed."

    return 1;
  fi
}

main || exit 1



