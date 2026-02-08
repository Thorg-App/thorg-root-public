```
install_if_missing  <what-to-install-and-check-for> 
install_if_missing  <what-to-install> [what-to-check-for]
```

## Usage
There are two ways to use this function:

1) When the command you are installing and command you are checking for are one and the same.
```shell
# Syntax:
install_if_missing <what-to-install-and-check-for>

# Example:
install_if_missing git
```

2) When the command you are installing and command you are checking for are different.
```shell
# Syntax:
install_if_missing <what-to-install> <what-to-check-for>

# Example:
install_if_missing coreutils realpath  
```
