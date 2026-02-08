# Appends a formatted error message to the globally defined error log file.
# Does NOT exit the script.
#
# Usage: _gt.throw.if_log_error_file_is_there_log_error "Your detailed error message"
_gt.throw.if_log_error_file_is_there_log_error() {
    echo.func "${@}" # Logging this might be too verbose if called often

    local error_message="${*:-"[empty-error-msg]"}"

    if [[ -z "${GT_ERROR_LOG_FILE:-}" ]]; then
        echo.log "GT_ERROR_LOG_FILE env variable is not defined skipping logging of error."
        return 0
    else
        echo.log "GT_ERROR_LOG_FILE=[${GT_ERROR_LOG_FILE:?}] logging error."
    fi

    # Append details using brace grouping for efficiency/atomicity
    {
        echo "--- ERROR ---"
        echo "Timestamp: $(date '+%Y-%m-%d %H:%M:%S %Z')"
        echo "Function Chain: $(function_chain)"
        echo "PWD: $PWD"
        echo "PID/Subshell: $$ / $BASHPID"
        echo "Message: ${error_message}"
        echo "--- END ERROR ---"
        echo "" # Blank line for readability
    } >> "${GT_ERROR_LOG_FILE:-}"

    # Check if the write failed (e.g., disk full, permissions changed)
    # This check is imperfect but better than nothing. $? reflects the 'echo' status.
    # The '}' status isn't directly checked easily, but echo failure is likely.
    local write_status=$?

    if [[ $write_status -ne 0 ]]; then
       echo "CRITICAL ERROR: Failed to write to error log file ${GT_ERROR_LOG_FILE:-}. Error was: ${error_message}" >&2
       return 1
    fi

    return 0
}
export -f _gt.throw.if_log_error_file_is_there_log_error
