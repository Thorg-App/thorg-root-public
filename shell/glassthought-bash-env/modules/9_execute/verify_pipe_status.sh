verify_pipe_status() {
  local pipe_status=("${PIPESTATUS[@]}")

  local idx=0
  for status in "${pipe_status[@]}"; do
    if [ "$status" -ne 0 ]; then
      interrupt "Error: Command at pipeline index [$idx] failed with exit_code=[$status]."
    fi

    ((idx++)) || true
  done
}
export -f verify_pipe_status