# Export this file from your .bashrc to set up the environment for thorg development
# environment shell scripts. Like so:
#
# export THORG_ROOT=/usr/local/workplace/thorg-root
# source "$THORG_ROOT/shell/env/thorg-env.sh"

color_red=$(tput setaf 1)
color_green=$(tput setaf 2)
color_reset=$(tput sgr0)
color_dim=$(tput dim)

__source_thorg_shell_module_impl(){
  echo.log "Starting to source thorg shell modules for timing use _GT_INCLUDE__TIME_STAMP_PRINT_ENABLED env var..."

  __source_thorg_shell_module_impl__source_dir() {
    local dir_to_source
    dir_to_source="${1:?dir to source files from}"

    for file in "${dir_to_source:?}"/*; do
        if [[ -f "$file" && ! "${file:?}" == *".test.sh" ]]; then
            include "$file"
        fi
    done
  }

  __source_thorg_shell_module_impl__source_dir "${THORG_ROOT:?}/shell/env/modules"
  __source_thorg_shell_module_impl__source_dir "${THORG_SERVER:?}/shell/modules_sourced_into_environment"

  echo.log "Done with sourcing thorg shell modules."
}

__source_thorg_shell_modules(){
  echo ""

  if [ -z "$THORG_ROOT" ]; then
      echo "${color_red}THORG_ROOT${color_reset} is not defined. Please define it in your ~/.bashrc prior to attempting to source this file."
      echo "Example lines to add to your ~/.bashrc:"
      echo "${color_green}export THORG_ROOT=/usr/local/workplace/thorg-root"
      echo "source \"\$THORG_ROOT/shell/env/thorg-env.sh\"${color_reset}"
      return 1
  fi

  __source_thorg_shell_module_impl

  echo ""
}

thorg.sourceShellEnv(){
  __source_thorg_shell_modules
}

_thorg_env_post_source_main.setup_node.set_to_desired_version(){
  echo.func "${@}"

   # Make sure we have the desired version installed prior to attempting to use it.
  eai2 nvm install "${THORG_NODE_VERSION:?}"

  # Use the version we just installed in current terminal session.
  eai2 nvm use "${THORG_NODE_VERSION:?}"

  # Set the default version for all future terminal sessions.
  # [Why We Care about Default Node Version](thorg://notes/boflt4ai2tjp2spdjf9expj)
  eai2 nvm alias default "${THORG_NODE_VERSION:?}"
}

_thorg_env_post_source_main.setup_node(){
  echo.func "${@}"

  if [[ "${_THORG_DONT_AUTO_SOURCE_NVM:-}" == "${TRUE:?}" ]]; then
    echo.log "_THORG_DONT_AUTO_SOURCE_NVM is true. Skipping _thorg_env_post_source_main.setup_node"
    return 0
  fi

  local nvm_dir="${NVM_DIR:?nvm dir is not found, [NVM Installation](thorg://notes/p1neum0kjkltgq18trtelwp)}"

  # [Why We Care about Default Node Version](thorg://notes/boflt4ai2tjp2spdjf9expj)
  local default_node_version="$(cat ${nvm_dir:?}/alias/default)"
  default_node_version="${default_node_version:-NOT_SET}"

  if [[ "${default_node_version:?}" == "${THORG_NODE_VERSION:?}" ]]; then
    echo.log "Node version matches desired ${THORG_NODE_VERSION:?}, not performing any action."
  else
    if is_under_jenkins; then
      # When we are under jenkins we should just attempt to set the node version that we desire.
      eai2 _thorg_env_post_source_main.setup_node.set_to_desired_version
    else
      # When we are sourcing the environment for developers of thorg, we should let
      # them know that we are going to change their default node version.
      cli.ask_yes_no "Default node version [${default_node_version:?}] does not match desired THORG_NODE_VERSION=[${THORG_NODE_VERSION:?}]. Are you ok with setting [${THORG_NODE_VERSION:?}] as default node version?" && {
            _thorg_env_post_source_main.setup_node.set_to_desired_version
          } || {
            echo.red "You said NO to setting node version to [${THORG_NODE_VERSION:?}]... Well things related to NodeJS might work, or might not work."
            sleep 2
            echo.yellow "Continuing..."
          }
    fi
  fi
}

thorg_env_post_source_main(){
  _thorg_env_post_source_main.setup_node
}

_thorg.pre_modules.source.glass_thought_env(){
  source ${THORG_ROOT:?}/shell/env/pre_modules/1_glassthought-env-includer.sh || {
    echo "Failed to source GT includer"
    return 1
  }

  glassthought-env-includer_MAIN || {
    echo "Failed to run glassthought-env-includer_MAIN"
    return 1
  }
}

thorg_env_MAIN(){
  _thorg.pre_modules.source.glass_thought_env || {
    echo "Failed to source glass thought env."
    return 1
  }

  thorg.sourceShellEnv

  thorg_env_post_source_main
}
thorg_env_MAIN






