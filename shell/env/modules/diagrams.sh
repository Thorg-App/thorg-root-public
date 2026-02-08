
# This is useful if you want to have 2 diagrams side by side one with
# original that are on port 7567 and the other generated with port 51111
# this allows opening the nodes either in VSCode or within the webview
# depending on the port configuration.
thorg.vault.diagrams.generate-port-switched-to-51111-in-links-AND-open(){
  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": generates a new graphml file with port 51111 in links. And opens generated file it."
    echo ""
    echo "NO-OP. Example calls:"

    # loop through every file in directory
    for file in "${THORG_VAULT:?}/assets/diagrams"/*; do
      # do something with the file
      local file_name=$(basename $file)

      echo.green "${FUNCNAME[0]} ${file_name:?}"
    done

    return 1
  fi

  local diagram_name="${1}"

  # set input and output file names
  input_file="${THORG_VAULT:?}/assets/diagrams/${diagram_name:?}"
  output_file="/tmp/generated_DONT_EDIT_${diagram_name}.graphml"

  # replace "7567" with "51111" and write to output file
  sed 's/7567/51111/g' "$input_file" > "$output_file"

  echo "Generated file: ${output_file:?}"

  # open generated file
  open "$output_file"
}
