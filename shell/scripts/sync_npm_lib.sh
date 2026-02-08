#!/usr/bin/env bash

_initialize_argument_variables() {
  DEPENDENT_PACKAGE_ROOT=""
  DEPENDENCY_PACKAGE_ROOT=""
  DEPENDENCY_PACKAGE_NPM_NAME=""
}

_parse_command_line_args() {
  while [[ $# -gt 0 ]]; do
    key="$1"

    case $key in
      --dependent-package-root)
      DEPENDENT_PACKAGE_ROOT="$2"
      shift
      shift
      ;;
      --dependency-package-root)
      DEPENDENCY_PACKAGE_ROOT="$2"
      shift
      shift
      ;;
      --dependency-package-npm-name)
      DEPENDENCY_PACKAGE_NPM_NAME="$2"
      shift
      shift
      ;;
      *)
      echo "Unknown flag: $1"
      return 1
      ;;
    esac
  done

  # Check if all variables are set
  if [ -z "$DEPENDENT_PACKAGE_ROOT" ] || [ -z "$DEPENDENCY_PACKAGE_ROOT" ] || [ -z "$DEPENDENCY_PACKAGE_NPM_NAME" ]; then
    echo.red "Please provide all required flags:"
    echo.red "--dependent-package-root <path_to_dependent_package_root_within_thorg_root>"
    echo.red "--dependency-package-root <path_to_dependency_package_root_within_thorg_root>"
    echo.red "--dependency-package-npm-name <npm_name_of_dependency_package>"
    return 1
  fi

  SRC_PATH="$THORG_ROOT/$DEPENDENCY_PACKAGE_ROOT"
  DEST_PATH="$THORG_ROOT/$DEPENDENT_PACKAGE_ROOT/node_modules/$DEPENDENCY_PACKAGE_NPM_NAME"
}

_verify_thorg_root_is_set() {
  if [[ -z "${THORG_ROOT}" ]]; then
    echo.red "THORG_ROOT not defined."
    _print_thorg_root_setup_instructions
    return 1
  fi
}

_print_thorg_root_setup_instructions() {
  echo.red "Please define THORG_ROOT as an environment variable containing absolute local path to folder containing $ROOT_SUB_FOLDER repo. For example, if your file structure is $HOME/dev/Thorg/$ROOT_SUB_FOLDER, set THORG_ROOT to $HOME/dev/Thorg."
  echo.red "If you are using bash:"
  echo.red "> echo export THORG_ROOT=$HOME/dev/Thorg >> ~/.bashrc"
}

_check_that_target_lib_exists_in_node_modules() {
  cd "$THORG_ROOT/$DEPENDENT_PACKAGE_ROOT" || return 1
  npm.install_local_package_if_missing "$DEPENDENCY_PACKAGE_NPM_NAME" || return 1

  if [ ! -d "$DEST_PATH" ]; then
    echo.red "$TARGET_NPM_LIB_NAME is a project dependency, but $DEST_PATH does not exist. Run"
    echo.red "> npm install"
    echo.red "to update dependency sources."
    return 1
  fi
}

_sync_src_and_dest_folders() {

  DEST_PATH="${DEST_PATH:?Error: DEST_PATH is not set or empty}"

  # Check to make sure that DEST_PATH is not set to root before removing files
  if [ "$DEST_PATH" = "/" ]; then
    echo "Error: DEST_PATH is set to root. Aborting."
    return 1
  fi

  echo.green "Syncing folders:"
  echo.green "SRC_PATH: $SRC_PATH"
  echo.green "DEST_PATH: $DEST_PATH"

  rm -rf "$DEST_PATH"/*
  cp -r "$SRC_PATH"/* "$DEST_PATH"
}

main() {
  _initialize_argument_variables
  _parse_command_line_args "$@" || return 1
  _verify_thorg_root_is_set || return 1
  _check_that_target_lib_exists_in_node_modules || return 1
  _sync_src_and_dest_folders || return 1
}

main "$@" || exit 1
