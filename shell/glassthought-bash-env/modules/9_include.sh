if [[ -z "${_gt_defMarker_9_include:-}" || "${_FORCE_SOURCE:-}" == "true" ]]; then
  _gt_defMarker_9_include=DEFINED

  # -z: returns true when value is empty.
  if [[ -z "${_GT_INCLUDE__TIME_STAMP_PRINT_ENABLED:-}" ]]; then
    # Default to not printing include metrics.
    _GT_INCLUDE__TIME_STAMP_PRINT_ENABLED=${FALSE:?}
  fi

  include() {
    local fileToInclude="$1"
    local now

    # -z: returns true when value is empty.
    if [[ -z "${fileToInclude}" ]]; then
      throw "File is required for include."
    fi

    local startMillis
    if [[ "${_GT_INCLUDE__TIME_STAMP_PRINT_ENABLED}" == ${TRUE:?} ]]; then
      put__now_millis now
      startMillis=${now:?}
    fi

    [[ -f "${fileToInclude}" ]] || throw "File=[${fileToInclude}] does NOT exists."
    # shellcheck disable=SC1090
    if ! source "${fileToInclude}"; then
      throw "Failed to include ${fileToInclude:?}"
    fi


    if [[ "${_GT_INCLUDE__TIME_STAMP_PRINT_ENABLED}" == ${TRUE:?} ]]; then
      put__now_millis now

      local time_taken_millis=$(( ${now:?} - startMillis ))

      _execute__log_execution_time_to_tsv "${startMillis:?}" "${time_taken_millis:?}" source ${fileToInclude}
    fi
  }
  export -f include



fi


