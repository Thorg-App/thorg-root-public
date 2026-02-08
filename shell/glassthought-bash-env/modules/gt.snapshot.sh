gt.snapshot.with_custom_message() {
  gt.if_help_display_doc_and_stop "${1}"

  GT_SNAPSHOT_CUSTOM_MESSAGE="${1}"
  shift
  ei gt.snapshot "$@"
}
export -f gt.snapshot.with_custom_message

_gt_no_op_for_snapshotting_with_printout() {
  echo.dim "No command ran. Just snapshot." >&2
}
export -f _gt_no_op_for_snapshotting_with_printout

gt.snapshot.without_running(){
  gt.snapshot _gt_no_op_for_snapshotting_with_printout
}
export -f gt.snapshot.without_running
# Refer to help/gt.snapshot.md
# shellcheck disable=SC2002
gt.snapshot() {
  install_if_missing ansifilter

  gt.if_help_display_doc_and_stop "${1}"
  local cmd="$*"
  export GT_SNAPSHOT_CMD="${cmd}"

  # Take the custom message (if it exists) and then unset it.
  local custom_message="${GT_SNAPSHOT_CUSTOM_MESSAGE}"
  GT_SNAPSHOT_CUSTOM_MESSAGE=""

  # Save the optional code file to include in the commit message and then unset it.
  local optional_code_file="$GT_SNAPSHOT_OPTIONAL_CODE_FILE_TO_INCLUDE_IN_MSG"
  export GT_SNAPSHOT_OPTIONAL_CODE_FILE_TO_INCLUDE_IN_MSG=""

  local start_dir="$PWD"
  local commit_msg_file="/tmp/gt-sandbox-commit-msg.md"

  ei pwd.verify.within.dir "${GT_SANDBOX_REPO:?}"

  # Set this before running the command, in case we change directories or something
  # within the running command.
  _gt.sandbox.set.GT_SANDBOX_PREFIXED_PWD

  # Run the command to see if it is successful.
  # Output will be in $CMD_RUN_RECORDING_FILE
  cmd.run.announce.record "${cmd}" || {
    echo.yellow "Command failed. But continuing to commit in case we are snapshotting failure case."
  }

  {
      # if custom commit message is set, then use it as the main message of commit.
      if [[ -n "${custom_message}" ]]; then
        echo "${custom_message}"
        echo ""
      fi

      echo "Snapshot of command: '${cmd}' in ${GT_SANDBOX_PREFIXED_PWD:?}"
      echo ""
      echo "### Recorded output of command:"
      echo '```'
      cat "${CMD_RUN_RECORDING_FILE:?}"
      echo '```'
      echo ""
  } | ansifilter > "${commit_msg_file}"


  cat "${commit_msg_file}"

  # If we are here, the command was successful.
  # We will commit the changes.
  ei cd "${GT_SANDBOX_REPO:?}"
  ei git add .
  ei git commit --file=${commit_msg_file}
  echo.green "Successfully ran command and committed changes with first commit."

  # --------------------------------------------------------------------------------
  # Second commit
  local first_commit_hash="$(git rev-parse HEAD)"
  # Use longer short hash to make sure as repository grows we do not run into hash collisions.
  export first_commit_hash_short="$(git rev-parse --short=20 HEAD)"

  mkdir -p "${GT_SANDBOX_REPO:?}/.gt-metadata/commit-messages"
  commit_msg_file="${GT_SANDBOX_REPO:?}/.gt-metadata/commit-messages/${first_commit_hash:?}.md"

  # --------------------------------------------------------------------------------
  # Formulate message of second commit
  export OPTIONAL_CODE_BLOCK=""
  if [[ -n "${optional_code_file}" ]]; then
    export code_type=""


    # if code type is empty
    # -z: returns true when value is empty.
    if [[ -z "${code_type}" ]]; then
      local extension=""
      # Only get extension if file has one (check for dot)
      if [[ "$optional_code_file" == *"."* ]]; then
          extension="${optional_code_file##*.}"
      fi

      if [[ "${extension}" == "sh" ]]; then
        export code_type="bash"
      else
        export code_type="${extension}"
      fi
    fi



    export code
    code="$(ei cat "${optional_code_file}")"

    OPTIONAL_CODE_BLOCK="$(templatize_relaxed_shell_syntax "${GT_BASH_ENV:?}/templates/gt_snapshot/_optional_code.md")"
  fi

  export ANSI_FILTERED_CMD_OUTPUT
  ANSI_FILTERED_CMD_OUTPUT="$(cat "${CMD_RUN_RECORDING_FILE:?}" | ansifilter)"

  export SNAPSHOT_CORE
  SNAPSHOT_CORE=$(templatize_relaxed_shell_syntax "${GT_BASH_ENV:?}/templates/gt_snapshot/_snapshot_core.md")

  templatize_relaxed_shell_syntax "${GT_BASH_ENV:?}/templates/gt_snapshot/main_commit_msg.md" > "${commit_msg_file}"


  ei cd "${GT_SANDBOX_REPO:?}"
  ei git add .
  ei git commit --file="${commit_msg_file}"
  echo.green "Successfully ran command and committed changes with second commit."

  templatize_relaxed_shell_syntax "${GT_BASH_ENV:?}/templates/gt_snapshot/main_copy_announce.md" | copy_announce

  ei cd "${start_dir}"
}
export -f gt.snapshot

gt.snapshot.last-command() {
  local last_cmd
  last_cmd="$(history | tail -n 2 | head -n 1 | awk '{$1=""; print $0}')"

  local last_cmd=$(str.trim "${last_cmd}")

  ei gt.sandbox.snapshot.run "${last_cmd:?}"
}
export -f gt.snapshot.last-command
