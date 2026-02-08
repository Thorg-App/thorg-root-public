# Checks if a path exists (file, directory, symlink, etc.).
# Does not check contents or permissions—only existence.
# Usage: path_exists <path>
# Returns: 0 if exists, 1 otherwise
path_exists() {
  if [[ "$#" -ne 1 ]]; then
    throw "Usage: path_exists <path>"
  fi

  if [[ -e "$1" ]]; then
    return 0
  else
    return 1
  fi
}
export -f path_exists