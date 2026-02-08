
# This function is meant to be called from beginning of scripts.
# Initializes/Clears the error log file for the script run.
#
# exports 'GT_ERROR_LOG_FILE' variable.
#
# GT_ERROR_LOG_FILE will be used to record errors from 'throw'. This helps to make
# sure any of the sub-script errors actually propagate upwards. While allowing us
# to add additional details for error troubleshooting.
gt.throw.clear_error_file() {
    echo.func "${@}" # Log function entry

    # --- Configuration Variable ---
    # Base name for the error log files stored in /tmp
    # Using a variable allows easy modification if needed.
    local _GT_SCRIPT_ERROR_LOG_BASE="/tmp/gt_error_log"

    # 1. Define the unique error filename using the main script's PID
    #    Using readonly makes it immutable after setting (within this shell instance)
    #    Exporting makes it available to subshells.
    export GT_ERROR_LOG_FILE="${_GT_SCRIPT_ERROR_LOG_BASE}.pid_${$}.log"

    # 2. Verify the variable was set (basic sanity check)
    if [[ -z "${GT_ERROR_LOG_FILE:-}" ]]; then
        # Use echo.red directly to STDERR as throw might not be reliable yet
        echo "FATAL: Could not define GT_ERROR_LOG_FILE. Exiting." >&2
        exit 2 # Use a distinct exit code for init failure
    fi

    echo.log "Using error log file: ${GT_ERROR_LOG_FILE:-}"

    # 3. Ensure the error file is clean at the start for this run
    rm -f "${GT_ERROR_LOG_FILE:-}"
    # Check if removal failed (e.g., permissions issue in /tmp)
    if [[ -e "${GT_ERROR_LOG_FILE:-}" ]]; then
         echo "FATAL: Could not clear existing error log file: ${GT_ERROR_LOG_FILE:-}. Check permissions. Exiting." >&2
         exit 2
    fi

     # Create an empty file to signify initialization
     touch "${GT_ERROR_LOG_FILE:-}" || {
        echo "FATAL: Could not touch error log file: ${GT_ERROR_LOG_FILE:-}. Exiting." >&2
        exit 2
     }

    return 0 # Explicit success
}
export -f gt.throw.clear_error_file


# --- Validation Function ---
# Checks the error log file at the end of a script run.
# If errors were logged, prints them and exits non-zero.
# If no errors, prints success message and exits zero.
# Cleans up the error log file.
#
# Pre-Requisite: gt.throw.clear_error_file has been called at beginning of the script.
gt.throw.validate_no_errors_in_file_and_exit() {
    echo.func "GT_ERROR_LOG_FILE=[${GT_ERROR_LOG_FILE:-}]" # Log function entry

    # Check if the global variable is set
    if [[ -z "${GT_ERROR_LOG_FILE:-}" ]]; then
        # This indicates a script structuring error - clear wasn't called or export failed.
        # Use throw? No, throw relies on the var. Use direct echo + exit.
        echo "FATAL VALIDATION ERROR: GT_ERROR_LOG_FILE variable is not set. Cannot validate script errors." >&2
        exit 3 # Use a distinct exit code for validation setup failure
    fi

    # Use -s to check if the file exists AND has a size greater than 0
    if [[ -s "${GT_ERROR_LOG_FILE:-}" ]]; then
        echo "" >&2 # Add spacing for readability on error output
        echo.red   "############################################" >&2
        echo.red   "# SCRIPT FINISHED WITH RECORDED ERRORS; GT_ERROR_LOG_FILE=[${GT_ERROR_LOG_FILE:-}]. Errors below ⤵️" >&2
        echo.red   "############################################" >&2
        # Send file content to stderr as it's error information
        cat "${GT_ERROR_LOG_FILE:-}" >&2

        echo.red   "############################################" >&2
        echo.red   "# SCRIPT FINISHED WITH RECORDED ERRORS; GT_ERROR_LOG_FILE=[${GT_ERROR_LOG_FILE:-}]. Errors ABOVE ⤴️" >&2
        echo.red   "############################################" >&2

        # DO NOT remove the file if there has been an issue
        # rm -f "${GT_ERROR_LOG_FILE:-}"

        exit 1 # Standard non-zero exit code for failure
    else
        echo "" >&2
        echo.green "############################################" >&2
        echo.green "# Script [$0] finished successfully (No errors logged) #" >&2
        echo.green "############################################" >&2
        rm -f "${GT_ERROR_LOG_FILE:-}" # Cleanup (remove empty or non-existent file)
        exit 0 # Standard success exit code
    fi
}
export -f gt.throw.validate_no_errors_in_file_and_exit


