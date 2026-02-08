gt_filter_commands_by_egrep_choose_with_fzf_run() {
    gt.if_help_display_doc_and_stop "${1}"

    # Ensures an egrep filter is provided
    local egrep_filter="${1:?You must provide an egrep filter}"
    shift

    # Filter available shell commands using the provided egrep expression
    local command
    command=$(compgen -ac | grep -E "${egrep_filter}" | sort | uniq | fzf --tiebreak=length)

    # Ensure a command is selected
    if [ -z "${command}" ]; then
        echo.yellow "No command selected."
        return 1
    fi

    # Create a temporary file with BASHPID to avoid conflicts
    # in a multi-process environment
    local temp_cmd_file="/tmp/gt_filter_commands_by_egrep_choose_with_fzf_run__cmd_to_run__${BASHPID}"

    echo -n "${command}" > "${temp_cmd_file}"
    if [[ $? -ne 0 ]]; then
        throw "Failed to write command to ${temp_cmd_file}"
    fi

    # Append arguments to the command if provided
    for arg in "$@"; do
        echo -n " \"$arg\"" >> "${temp_cmd_file}"
        if [[ $? -ne 0 ]]; then
            throw "Failed to write arguments to ${temp_cmd_file}"
        fi
    done

    # Record and run the command
    if [[ -d "$HOME/my_data" ]]; then
        cat "${temp_cmd_file}" >> "$HOME/my_data/command_history.txt"
        echo "" >> "$HOME/my_data/command_history.txt"
    fi

    # Add the command to the history without executing it, so that it can
    # be re-run later.
    history.add_to_history_without_executing "$(cat ${temp_cmd_file})"

    echo.log "Running command: ${command} with arguments: [$*]"

    # Perform the actual command execution.
    #
    # shellcheck disable=SC1090
    source "${temp_cmd_file}"

    echo.log "Finished running command: ${command} with arguments: [$*]"

    # Cleanup temporary files
    rm "${temp_cmd_file}"
}
export -f gt_filter_commands_by_egrep_choose_with_fzf_run
