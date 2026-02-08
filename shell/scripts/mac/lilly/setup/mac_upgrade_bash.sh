#!/bin/bash

# update_bash.sh - Install bash 5 via Homebrew and set as default shell
# Must be run with sudo for changing default shell

set -e

# Check if brew is installed
if ! command -v brew >/dev/null 2>&1; then
    echo "Error: Homebrew is not installed. Please install Homebrew first."
    exit 1
fi

echo "Current bash version: $BASH_VERSION"
echo "Current bash path: $BASH"
echo ""

# Install bash 5 via Homebrew
echo "Installing bash via Homebrew..."
brew install bash

# Get the path to Homebrew's bash
BREW_BASH="$(brew --prefix)/bin/bash"

if [ ! -x "$BREW_BASH" ]; then
    echo "Error: Failed to install bash via Homebrew"
    exit 1
fi

echo ""
echo "Installed bash version: $($BREW_BASH --version | head -n1)"
echo "Installed bash path: $BREW_BASH"
echo ""

# Check if brew bash is already in /etc/shells
if ! grep -q "^$BREW_BASH$" /etc/shells; then
    echo "Adding $BREW_BASH to /etc/shells..."
    echo "This requires sudo access."
    echo "$BREW_BASH" | sudo tee -a /etc/shells >/dev/null
    echo "✓ Added to /etc/shells"
else
    echo "✓ $BREW_BASH already in /etc/shells"
fi

echo ""

# Change default shell
CURRENT_SHELL="$(dscl . -read ~/ UserShell | sed 's/UserShell: //')"
if [ "$CURRENT_SHELL" = "$BREW_BASH" ]; then
    echo "✓ Default shell is already set to $BREW_BASH"
else
    echo "Changing default shell to $BREW_BASH..."
    echo "This requires your password."
    chsh -s "$BREW_BASH"
    echo ""
    echo "✓ Default shell changed successfully!"
    echo ""
    echo "⚠️  You need to restart your terminal or open a new terminal window"
    echo "   for the changes to take effect."
fi

echo ""
echo "Current shell: $CURRENT_SHELL"
echo "New shell will be: $BREW_BASH"
echo ""
echo "To verify after restarting terminal, run:"
echo "  echo \$BASH_VERSION"