main() {
  local log_path
  log_path="$(thorg_dev.vs_ext.out_file.path)" || throw "Failed to execute [thorg_dev.vs_ext.out_file.path]"

  cli.ask_yes_or_no "Are you sure you want to remove: ${log_path:?}?" && {
    rm "${log_path:?}"
  }
}

main "${@}" || exit 1
