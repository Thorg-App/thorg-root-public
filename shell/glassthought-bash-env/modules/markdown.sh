# Function to search for Markdown files in a given directory recursively,
# optionally filtering by the age of the files in minutes.
# Allows the user to select a file using fzf, and then render it using catmd.
#
# ## Example usage
# search_markdown_file_names_and_render /path/to/your/markdown/files
# search_markdown_file_names_and_render /path/to/your/markdown/files 10  (For files modified in the last 10 minutes)
#
# ## Example function wrappers:
#
# shell_cli_notes.find() {
#  search_markdown_file_names_and_render "$DENDRON_NOTES"
# }
# alias nf=shell_cli_notes.find
#
# shell_cli_notes.find.copy() {
#  search_markdown_file_names_and_render "$DENDRON_NOTES" | copy_announce
# }
search_markdown_file_names_and_render() {
  # Ensure required dependencies are installed
  brew_install_if_missing "fzf"
  brew_install_if_missing "glow"

  # Validate and sanitize the directory argument
  local dir="${1:?Error: Provided path (arg1) is missing.}"

  # Get the optional file age in minutes argument
  local file_age_in_minutes="$2"

  # Validate the directory argument
  if [[ ! -d "$dir" ]]; then
    echo "Error: Provided path is not a valid directory."
    return 1
  fi

  local -a find_command=("find" "$dir" "-name" "*.md")

  # If file age in minutes is provided, filter files that were modified
  # in the last 'file_age_in_minutes' minutes
  if [[ -n "$file_age_in_minutes" ]]; then
    find_command+=("-mmin" "-$file_age_in_minutes")
  fi

  # Execute the find command and pipe it to fzf for interactive selection
  local selected_file=$( "${find_command[@]}" | sed "s|^$dir/||" | fzf )

  # Check if a file has been selected
  if [[ -z "$selected_file" ]]; then
    echo "No Markdown file selected. Exiting."
    return 1
  fi

  echo "FILE: $selected_file"

  # Concatenate the base directory to the selected file to get the absolute path
  local selected_file_absolute_path="${dir}/${selected_file}"

  # Render the selected Markdown file using catmd
  glow "$selected_file_absolute_path"
}
