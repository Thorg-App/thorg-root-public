# [intellij_external_tools.project_dir.open_in_cursor](thorg://notes/4kmfiub72y4n0pzt1uoog8q)
intellij_external_tools.project_dir.open_in_cursor(){
  echo.func "${@}"

  local project_dir="${1:?project_dir}"
  local file="${2}"
  local line="${3:-1}"
  local column="${4:-1}"

  cdi "${project_dir:?}"

  # To enable working across multiple workspaces at the same time:
  # We don't wanna have a --reuse-window flag here to allow multiple
  # instances of cursor to be opened.
  eai2 cursor "${project_dir:?}"

  if [ -n "${file}" ]; then
    eai2 cursor --reuse-window -g "${file:?}:${line:?}:${column:?}"
  fi
}

# [Open_in_vscode](thorg://notes/ex7s35eiiqtkt9iioin1tp7)
intellij_external_tools.project_dir.open_in_vscode(){
  echo.func "${@}"

  local project_dir="${1:?project_dir}"
  local file="${2}"
  local line="${3:-1}"
  local column="${4:-1}"

  cdi "${project_dir:?}"

  # To enable working across multiple workspaces at the same time:
  # We don't wanna have a --reuse-window flag here to allow multiple
  # instances of VSCode to be opened. This is most needed to allow execution
  eai2 code "${project_dir:?}"

  if [ -n "${file}" ]; then
    eai2 code --reuse-window -g "${file:?}:${line:?}:${column:?}"
  fi
}
