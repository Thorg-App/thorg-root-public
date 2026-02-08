# Deletes files AND empty directories within a specified directory owned by the current user
# that are older than X seconds, based on modification time. Performs a two-pass deletion.
#
# Usage: dir.mac.delete_old_items_by_seconds <target_directory> <seconds>
#   target_directory: Required. The directory to search within.
#   seconds: Required. Number of seconds. Items whose data/metadata was last
#            modified more than this many seconds ago will be targeted.
#
# Note: Uses modification time comparison against an epoch timestamp (-newermt @<epoch>),
#       relies on the 'gnu_find' wrapper function to ensure GNU find compatibility
#       (using 'gfind' via 'findutils' on macOS).
#       Processes items inside the target directory (-mindepth 1), targets only items
#       owned by the current user (-user).
#       Pass 1: Deletes matching files.
#       Pass 2: Deletes matching directories that are now empty (using -depth).
#
# Depends on: gnu_find, isOnMac, install_if_missing, echo.func, echo.log, echo.yellow, throw
#
# VibedIn("Created by Gemeni2.5; reviewed by o3-mini-high; Adapted by Gemini to use gnu_find; Implemented two-pass delete")
dir.mac.delete_old_items_by_seconds() {
    # Log function entry with arguments for traceability
    echo.func "${@}"

    # Validate arguments
    if [[ "$#" -ne 2 ]]; then
        throw "Illegal number of parameters. Expected 2, but got $#. Usage: dir.mac.delete_old_items_by_seconds <target_directory> <seconds>"
    fi

    # Define local variables from arguments
    local target_dir="${1:?Target directory is required}"
    local seconds="${2:?Seconds value is required}"
    local current_user
    local now_epoch
    local cutoff_epoch
    local find_exit_status # Reusable exit status variable

    # Get the current user reliably
    current_user=$(whoami) || throw "Could not determine current user using whoami."
    [[ -z "$current_user" ]] && throw "Current user name is empty." # Defensive check

    # Input validation: Ensure 'seconds' is a non-negative integer
    if ! [[ "$seconds" =~ ^[0-9]+$ ]]; then
        throw "Invalid input for seconds: Must be a non-negative integer. Received: '${seconds}'"
    fi

    # Validate target directory exists and is actually a directory
    if [[ ! -d "$target_dir" ]]; then
        echo.log "dir.mac.delete_old_items_by_seconds: target_dir=[$target_dir] is not a directory. Possibly already deleted; skipping."
        return 0
    fi

    # Calculate the cutoff time in seconds since the Unix Epoch (Jan 1, 1970 UTC)
    now_epoch=$(date +%s) || throw "Could not get current time (epoch seconds) using 'date +%s'."
    cutoff_epoch=$((now_epoch - seconds))

    # Handle potential edge case where seconds specified is huge
    if [[ "$cutoff_epoch" -lt 0 ]]; then
        echo.yellow "[Warning] Specified seconds (${seconds}) results in a cutoff time before the Unix Epoch. Setting cutoff to 0 (start of Epoch)."
        cutoff_epoch=0
    fi

    # --- Pass 1: Delete Files ---
    echo.log "Pass 1: Deleting files in '${target_dir}' owned by '${current_user}' older than ${seconds} seconds (epoch <= ${cutoff_epoch})..."
    gnu_find "${target_dir}" -mindepth 1 -user "${current_user}" \! -newermt "@${cutoff_epoch}" -type f -delete || {
        find_exit_status=$?
        # Exit status 1 might just mean some files couldn't be deleted (permissions?). Decide if this is fatal.
        # For robust cleanup, maybe log warning and continue? For now, we throw.
        throw "Pass 1 (Files): Failed to delete one or more files in '${target_dir}'. Check permissions. gnu_find exit status: ${find_exit_status}"
        # Example alternative (warning instead of throw):
        # echo.yellow "[Warning] Pass 1 (Files): Failed to delete one or more files. Exit status: ${find_exit_status}. Continuing to directory cleanup."
    }

    # --- Pass 2: Delete Empty Directories ---
    echo.log "Pass 2: Deleting empty directories in '${target_dir}' owned by '${current_user}' older than ${seconds} seconds (epoch <= ${cutoff_epoch})..."
    # -depth is crucial: process contents before the directory, ensuring we check emptiness correctly bottom-up.
    # -empty ensures we only delete dirs that are now empty (either originally or after Pass 1).
    gnu_find "${target_dir}" -mindepth 1 -user "${current_user}" \! -newermt "@${cutoff_epoch}" -depth -type d -empty -delete || {
        find_exit_status=$?
        # Failure here might mean inability to delete an empty, old dir (permissions?) or other find error.
        throw "Pass 2 (Dirs): Failed to delete one or more empty directories in '${target_dir}'. Check permissions. gnu_find exit status: ${find_exit_status}"
        # Example alternative (warning instead of throw):
        # echo.yellow "[Warning] Pass 2 (Dirs): Failed to delete one or more empty directories. Exit status: ${find_exit_status}."
    }

    # --- Deletion Complete ---
    echo.log "Deletion process completed for files and empty directories in '${target_dir}' owned by '${current_user}' older than ${seconds} seconds."

    # Functions should generally return 0 on success
    return 0
}
# Export the function so it's available in subshells, if needed.
export -f dir.mac.delete_old_items_by_seconds
