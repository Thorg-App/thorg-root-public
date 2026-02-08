#!/bin/bash

# install_brew.sh - Install Homebrew if missing (compatible with old bash)
# Works with bash 3.2+ (default on older macOS versions)

set -e

# Check if brew is already installed
if command -v brew >/dev/null 2>&1; then
    echo "✓ Homebrew is already installed at: $(command -v brew)"
    brew --version
    exit 0
fi

echo "Homebrew not found. Installing..."

# Check if we're on macOS
if [ "$(uname)" != "Darwin" ]; then
    echo "Error: This script is for macOS only"
    exit 1
fi

# Check for required tools
if ! command -v curl >/dev/null 2>&1; then
    echo "Error: curl is required but not found"
    exit 1
fi

# Determine architecture
ARCH="$(uname -m)"
if [ "$ARCH" = "arm64" ]; then
    BREW_PREFIX="/opt/homebrew"
else
    BREW_PREFIX="/usr/local"
fi

echo "Installing Homebrew to $BREW_PREFIX..."

# Download and run the official Homebrew install script
# https://github.com/Homebrew
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"

# Add brew to PATH for current session
if [ -x "$BREW_PREFIX/bin/brew" ]; then
    eval "$($BREW_PREFIX/bin/brew shellenv)"

    # Suggest adding to shell profile
    SHELL_NAME="$(basename "$SHELL")"
    case "$SHELL_NAME" in
        bash)
            PROFILE_FILE="$HOME/.bash_profile"
            ;;
        zsh)
            PROFILE_FILE="$HOME/.zprofile"
            ;;
        *)
            PROFILE_FILE="$HOME/.profile"
            ;;
    esac

    echo ""
    echo "✓ Homebrew installed successfully!"
    echo ""
    echo "To use brew in future terminal sessions, add this to your $PROFILE_FILE:"
    echo ""
    echo "  eval \"\$($BREW_PREFIX/bin/brew shellenv)\""
    echo ""
    echo "Or run this command to add it automatically:"
    echo ""
    echo "  echo 'eval \"\$($BREW_PREFIX/bin/brew shellenv)\"' >> $PROFILE_FILE"
    echo ""

    # Verify installation
    brew --version
else
    echo "Error: Homebrew installation failed"
    exit 1
fi