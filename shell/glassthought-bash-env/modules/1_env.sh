# This log file does NOT have PID as with PID it becomes much harder (non-ergonomic)
# to tail the log file from a different terminal window.
# GT__ECHO_LOG__SHOULD_LOG_TO_FILE
env.set_env_var_if_empty GT__ECHO_LOG__SHOULD_LOG_TO_FILE "${FALSE:?}"

# -z: returns true when value is empty.
if [[ -z "${GT__SHARED_DIR_TYPICALLY_UNDER_HOME:-}" ]]; then
  export GT__SHARED_DIR_TYPICALLY_UNDER_HOME="$HOME/.glassthought_bash"
  mkdir -p "${GT__SHARED_DIR_TYPICALLY_UNDER_HOME}"
fi

export GT__SHARED_DIR_TYPICALLY_UNDER_HOME__TMP_DIR="${GT__SHARED_DIR_TYPICALLY_UNDER_HOME:?}/tmp"

export GT__EXECUTION_LOG_DIR="${GT__SHARED_DIR_TYPICALLY_UNDER_HOME__TMP_DIR:?}/execution_log"
export GT__EXECUTE_FILES_DIR="${GT__SHARED_DIR_TYPICALLY_UNDER_HOME__TMP_DIR:?}/execute_files"
export GT__MISC_TMP_FILES="${GT__SHARED_DIR_TYPICALLY_UNDER_HOME__TMP_DIR:?}/misc_tmp_files"
export GT__LOG_FILES_DIR="${GT__SHARED_DIR_TYPICALLY_UNDER_HOME__TMP_DIR:?}/logs"

export GT__ECHO_LOG_FILE="${GT__LOG_FILES_DIR:?}/log_file__pid_$$.txt"
export GT__ECHO_LOG_FILE_CROSS_PID="${GT__LOG_FILES_DIR:?}/log_file__cross_pid.txt"
mkdir -p "${GT__LOG_FILES_DIR:?}"


glassthought_bash_hard_clean_tmp_files(){
  rm -rf "${GT__SHARED_DIR_TYPICALLY_UNDER_HOME__TMP_DIR:?}"
}
export -f glassthought_bash_hard_clean_tmp_files