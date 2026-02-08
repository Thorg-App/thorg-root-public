# Function: file_paths.print_paths_recursively
# Description:
# Prints the full paths of files and directories within the specified directory recursively.
#
# Supports optional filtering by a glob pattern (e.g., '*.sh').
#
# Usage:
#   file_paths.print_paths_recursively [directory] [pattern]
#
# Parameters:
#   directory - The root directory to start the search from (default is the current working directory).
#   pattern   - An optional glob pattern to filter the file names (e.g., '*.sh'). Defaults to all files if not specified.
#
# Example:
#   file_paths.print_paths_recursively /path/to/dir '*.sh'
file_paths.print_paths_recursively() {
    local dir="${1-"${PWD}"}"
    local pattern="${2:-*}"

    echo.log "Printing full paths under ${dir:?} recursively with pattern '${pattern}':"
    gnu_find -L "${dir:?}" -name "${pattern}" -print
}
export -f file_paths.print_paths_recursively
