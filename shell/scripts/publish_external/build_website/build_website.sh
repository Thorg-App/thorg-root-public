#!/usr/bin/env bash
__enable_bash_strict_mode__

# Build Dendron website for external notes
# Output: dendron_notes_external/docs/
#
# This script:
# - Sets up Node 18 environment via NVM
# - Cleans previous build artifacts
# - Runs Dendron publish commands to generate static site
# - Outputs to dendron_notes_external/docs/



include ${THORG_ROOT:?}/shell/scripts/publish_external/common/env_variables.sh

check_workspace_exists() {
  echo.func "${@}"

  if [[ ! -d "${WORKSPACE_FOR_EXTERNAL_PUBLISH}" ]]; then
    throw "ERROR: Dendron workspace not found at [${WORKSPACE_FOR_EXTERNAL_PUBLISH}]"
  fi

  if [[ ! -f "${WORKSPACE_FOR_EXTERNAL_PUBLISH}/dendron.yml" ]]; then
    throw "ERROR: dendron.yml not found at [${WORKSPACE_FOR_EXTERNAL_PUBLISH}/dendron.yml]"
  fi

  echo "✓ Dendron workspace exists at [${WORKSPACE_FOR_EXTERNAL_PUBLISH}]"
}

_validate_prerequisites() {
  echo.func "${@}"

  ei2 shell.is_command_defined nvm

  check_workspace_exists
}

# Node Environment Setup

setup_node_environment() {
  echo.func "${@}"

  echo "Setting up Node ${NODE_VERSION} environment..."

  # Check if nvm is already available (might be in PATH or already sourced)
  if ! shell.is_command_defined nvm; then
    # Try to source NVM from common locations
    if [[ -s "${HOME}/.nvm/nvm.sh" ]]; then
      source "${HOME}/.nvm/nvm.sh"
    else
      throw "ERROR: Could not find nvm.sh to source and nvm command not in PATH"
    fi
  fi
  ei2 shell.is_command_defined nvm


  # Install Node 18 if not present
  eai2 nvm install "${NODE_VERSION}"

  # Activate Node 18
  eai2 nvm use "${NODE_VERSION}"

  # Force NVM to come ahead in the PATH so that even if we have
  # node installed with brew or other package managers, we use the nvm one.
  export PATH="$(dirname "$(nvm which ${NODE_VERSION})"):${PATH}"

  # Verify Node is active
  local node_version
  node_version=$(node --version)
  echo "✓ Node active: ${node_version}"
}

# Cleanup Functions

cleanup_build_directories() {
  echo.func "${@}"

  eai2 rm -rf "${NEXT_DIR:?}"

  echo "✓ Build directories cleaned"
}

# Build Functions

build_website() {
  echo.func "${@}"

  cdi "${WORKSPACE_FOR_EXTERNAL_PUBLISH}"

  # npx automatically downloads and caches the specified Dendron CLI version
  # No need to install globally first
  echo "Running Dendron publish init (npx will download CLI if needed)..."
  # Use eai2_capture_out for verbose command
  # This captures output to files to save tokens
  eai2 npx "@dendronhq/dendron-cli@${DENDRON_CLI_VERSION}" publish init

  echo.bold "Running Dendron publish export..."
  # Use eai2_capture_out for verbose command
  eai2 npx "@dendronhq/dendron-cli@${DENDRON_CLI_VERSION}" publish export

  [[ -f "${OUT_INDEX_FILE:?}" ]] || throw "File was not found at [${OUT_INDEX_FILE:?}]"

  echo "✓ Website built successfully"
  echo "  Output: ${OUT_DIR:?}"
}

# Main Function

main() {
  echo.func "${@}"

  echo "========================================="
  echo "Building Dendron External Notes Website"
  echo "========================================="

  eai2 setup_node_environment
  eai2 _validate_prerequisites
  eai2 cleanup_build_directories

  eai2 $THORG_ROOT/dendron_notes_external/css/build.sh
  eai2 build_website

  echo ""
  echo "========================================="
  echo "Build completed successfully!"
  echo "Output directory: ${WORKSPACE_FOR_EXTERNAL_PUBLISH}/docs/"
  echo "========================================="
}

# Run main function
main "$@"
