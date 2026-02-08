# brew_install_if_missing Function

## Description
The `brew_install_if_missing` function is used to install a package using Homebrew if it's not already installed.

## Usage
There are two ways to use this function:

1) When the command you are installing and command you are checking for are one and the same.
```shell
# Syntax:
brew_install_if_missing <what-to-install-and-check-for>

# Example:
brew_install_if_missing git
```

2) When the command you are installing and command you are checking for are different.
```shell
# Syntax:
brew_install_if_missing <what-to-install> <what-to-check-for>

# Example:
brew_install_if_missing coreutils realpath  
```

