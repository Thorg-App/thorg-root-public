# Related note to log processing:
# [thorg server out_log_file_processing](thorg://notes/sl8slsmg5ek2npak8ea1pgy)

export _THORG_DEV_START_OF_JQ_VAL_TYPE_MISSING_MSG="start_of_type is missing. Example: METRIC_"

thorg_dev.server.out_file.tail.jq_select.log_lines.with_metrics(){
  thorg_dev.server.out_file.tail | thorg_log_select.log_lines.with_metrics
}
export -f thorg_dev.server.out_file.tail.jq_select.log_lines.with_metrics

thorg_dev.server.out_file.tail.jq_select.log_lines.with_value_type_that_starts_with(){
  local start_of_type="${1:?"${_THORG_DEV_START_OF_JQ_VAL_TYPE_MISSING_MSG:?}"}"

  thorg_dev.server.out_file.tail | thorg_log_select.log_lines.with_value_type_that_starts_with "${start_of_type:?}"
}
export -f thorg_dev.server.out_file.tail.jq_select.log_lines.with_value_type_that_starts_with

thorg_dev.server.out_file.tail.jq_select.only_values.with_metrics(){
  thorg_dev.server.out_file.tail | thorg_log_select.only_values.with_metrics
}
export -f thorg_dev.server.out_file.tail.jq_select.only_values.with_metrics

thorg_dev.server.out_file.tail.jq_select.only_values.with_value_type_that_starts_with(){
  local start_of_type="${1:?"${_THORG_DEV_START_OF_JQ_VAL_TYPE_MISSING_MSG:?}"}"

  thorg_dev.server.out_file.tail | thorg_log_select.only_values.with_value_type_that_starts_with "${start_of_type:?}"
}
export -f thorg_dev.server.out_file.tail.jq_select.only_values.with_value_type_that_starts_with

thorg_dev.server.out_file.path(){
  # Consider adding endpoint from thorg server that would give the current log file instead.
  echo "${THORG_WORKSPACE_DIR:?}/.thorg/tmp/server/out.jsonl"
}
export -f thorg_dev.server.out_file.path

thorg_dev.server.out_file.cat(){
  cat "$(thorg_dev.server.out_file.path)"
}
export -f thorg_dev.server.out_file.cat

thorg_dev.server.out_file.cat.jq(){
  thorg_dev.server.out_file.cat | jq -c
}
export -f thorg_dev.server.out_file.cat.jq

thorg_dev.server.out_file.clear(){
  _thorg_dev.out_file.clear "$(thorg_dev.server.out_file.path)"
}
export -f thorg_dev.server.out_file.clear

thorg_dev.server.out_file.tail(){
  local log_path
  log_path="$(thorg_dev.server.out_file.path)"
  echo.log "Tailing thorg server out file: ${log_path:?}"

  tail -F "${log_path:?}"
}
export -f thorg_dev.server.out_file.tail

thorg_dev.server.out_file.tail.jq(){
  thorg_dev.server.out_file.tail | jq_unbuffered -c
}
export -f thorg_dev.server.out_file.tail.jq

thorg_dev.server.out_file.open_in.intellij(){
  intellij.silently_open "$(thorg_dev.server.out_file.path)"
}
export -f thorg_dev.server.out_file.open_in.intellij

thorg_dev.server.out_file.tail.errors_and_above(){
  thorg_dev.server.out_file.tail | thorg_log_select.log_lines.errors_and_above
}
export -f thorg_dev.server.out_file.tail.errors_and_above
