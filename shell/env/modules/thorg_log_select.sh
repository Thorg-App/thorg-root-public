# Related note to log processing:
# [thorg server out_log_file_processing](thorg://notes/sl8slsmg5ek2npak8ea1pgy)

# Filters down to only the values within the log that are of type METRIC_XXX
thorg_log_select.only_values.with_metrics(){
  thorg_log_select.only_values.with_value_type_that_starts_with "METRIC_"
}
export -f thorg_log_select.only_values.with_metrics

# Filters down to only the values within the log that are of type
# that starts with the given string
thorg_log_select.only_values.with_value_type_that_starts_with(){
  local start_of_type="${1:?"${_THORG_DEV_START_OF_JQ_VAL_TYPE_MISSING_MSG:?}"}"

  jqu ".values[] | select(.type | startswith(\"${start_of_type:?}\"))"
}
export -f thorg_log_select.only_values.with_value_type_that_starts_with

# Filters down to log lines that have values of type METRIC_XXX
thorg_log_select.log_lines.with_metrics(){
  thorg_log_select.log_lines.with_value_type_that_starts_with "METRIC_"
}
export -f thorg_log_select.log_lines.with_metrics

# Filters down to log lines that have values of type that starts with the given string
thorg_log_select.log_lines.with_value_type_that_starts_with(){
  local start_of_type="${1:?"${_THORG_DEV_START_OF_JQ_VAL_TYPE_MISSING_MSG:?}"}"

  jqu "select(.values[]?.type | startswith(\"${start_of_type:?}\"))"
}
export -f thorg_log_select.log_lines.with_value_type_that_starts_with

thorg_log_select.log_lines.errors_and_above(){
  grep -E '"level":"ERROR"|"level":"FATAL"|"level":"SEVERE"'
}
export -f thorg_log_select.log_lines.errors_and_above
