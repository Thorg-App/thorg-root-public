# Function to find directories (recursively) with a specific name
#
# Usage:
#   find.directories_with_name <dir_name> [start_dir]
#
# Parameters:
#   - <dir_name>: (Required) The name of the directory to search for.
#   - [start_dir]: (Optional) The directory from which to start the search.
#                  If not provided, defaults to the current directory (".").
#
# Example usage:
#   To find all .gradle directories starting from the current directory:
#     find.directories_with_name ".gradle"
#
#   To find all .gradle directories starting from a specific directory:
#     find.directories_with_name ".gradle" "/path/to/start"
#
find.directories_with_name() {
  local dir_name="${1:?Directory name required}"  # Directory name is required
  local start_dir="${2:-.}"  # Default to current directory if not provided

  find "$start_dir" -type d -name "$dir_name" -print
}
export -f find.directories_with_name
