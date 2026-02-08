PATH_main() {
  # If we are on MAC
  if is_mac; then
    # Then we need brew to be in the PATH, as available installer.
    if ! command -v brew &> /dev/null; then
      echo.log "command=brew is missing. Let's see if we can guess the PATH to it."

      local expect_brew_path="/opt/homebrew/bin"

      if [ -d "$expect_brew_path" ]; then
        export PATH="$expect_brew_path:$PATH"
      else
        throw "We looked for [brew] as a command, and did not find it. We tried to add add directory=[$expect_brew_path] to PATH but that directory was not there (maybe you have brew somewhere else). Anyway add brew to your PATH and then try source the thorg env again."
      fi
    fi
  fi
}
PATH_main

