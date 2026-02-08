history.add_to_history_without_executing() {
  # Add to history without executing
  history -s "$@"
}
export -f history.add_to_history_without_executing
