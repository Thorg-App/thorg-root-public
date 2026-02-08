# Note this will be used by init.sh to initialize repo. Hence, we should
# not depend on custom functions or variables from init.sh.

init_submodules() {
  echo "Starting submodule init."
  git submodule update --init --recursive || {
    echo "Error: Failed to initialize submodules."
    return 1
  }
  echo "Finished with submodule init successfully."
}

# Adding this to make it easier to initialize submodules (a more discoverable script).
init_main(){
  init_submodules || {
    echo "Error: Failed to initialize submodules."
    return 1
  }

  ./_init_ktlint_plugin_for_intellij.sh || {
    echo "Error: Failed to initialize ktlint plugin for IntelliJ."
    return 1
  }

  ./source/libraries/kotlin-mp/init.sh || {
    echo "Error: Failed to initialize kotlin-mp."
    return 1
  }

  echo "init.sh finished"
  echo "--------------------------------------------------------------------------------"
}

init_main || {
  echo "Error: Failed to initialize."
  exit 1
}
