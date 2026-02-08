alias idea.bashrc="idea ~/.bashrc"

thorg_root_source.search_files_for_regex_AND_open_in_intellij(){
  # findtutils is the package holding `gfind` utility
  install_if_missing findutils gfind
  install_if_missing ripgrep rg

  local regex="${1:?regex to search THORG_ROOT.}"
  echo "Looking for files matching regex: ${regex:?} in ${THORG_ROOT:?}/source"

  gfind "${THORG_ROOT}/source" \( -path "*/build/*" -o -path "*/node_modules/*" \) -prune -o \( -type f -exec rg --with-filename --line-number --no-heading --color=never '' {} + \) \
   | grep -E "${regex:?}" \
  | while read -r selection; do
      echo ""
      echo "Selection: $selection"
      filename=$(echo "$selection" | cut -d':' -f1)
      line=$(echo "$selection" | cut -d':' -f2)
      intellij.open_file_at_line "${filename:?}" "${line:?}"
    done
}

