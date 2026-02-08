# Removes all artifacts from the local Maven repository that match the given pattern.
#
# Arguments:
# $1 (Required): The search pattern to match against the artifacts in the local Maven repository.
# $2 (Optional): Set to '--dry-run' to only show the directories that would be deleted
#                without actually deleting them.
clear_maven_local_cache_for_pattern() {
    local base_dir="${HOME}/.m2/repository"
    local pattern="${1:?You must provide a search pattern, e.g., 'com.example.*'}"
    local dry_run="${2:-}"

    echo.dim "Searching for libraries matching pattern '${pattern}' in ${base_dir}..."

    # Find directories matching the pattern
    local matches
    matches=$(find "${base_dir}" -type d -name "${pattern}")

    if [ -z "${matches}" ]; then
        echo.dim "No matches found for pattern '${pattern}'."
        return 0
    fi

    if [ "${dry_run}" == "--dry-run" ]; then
        echo.dim "Dry run mode: The following directories would be deleted:"
        echo.dim "${matches}"
    else
        echo.dim "Deleting the following directories:"
        echo.dim "${matches}"
        # Delete matching directories
        echo "${matches}" | xargs rm -rf
        verify_pipe_status
        echo "Deletion completed for pattern '${pattern}'."
    fi
}
export -f clear_maven_local_cache_for_pattern


thorg_dev.clear_maven_local_cache_for_our_patterns() {
    # ## Patterns
    #
    # ### "thorg"/"asgard" pattern
    #   Self explanatory, these are the main naming of our project.
    #
    # ### "THORG" pattern
    #   There were some files like
    #   ./org/apache/lucene/lucene-benchmark/9.8.5-THORG_LUCENE/lucene-benchmark-9.8.5-THORG_LUCENE.pom
    #   that were not being deleted by the '*thorg*' pattern.
    #
    # ### lucene
    #   Search engine.
    patterns=("thorg" "THORG" "lucene" "asgard")

    for pattern in "${patterns[@]}"; do
        clear_maven_local_cache_for_pattern "*$pattern*"
    done
}
export -f thorg_dev.clear_maven_local_cache_for_our_patterns

thorg_dev.open_in_vs_code_new_window(){
  shell.is_command_defined code || throw "vscode cli is not found refer to [VSCode CLI](http://www.glassthought.com/notes/j1fuznlbbqfy49r7ocloqjd)"

  local path="${1:?path to open in vscode}"

  # --new-window:	Opens a new session of VS Code instead of restoring
  #               the previous session.
  code --new-window "${path}"
}
export -f thorg_dev.open_in_vs_code_new_window


# Runs the sanity check script at THORG_ROOT
#
# Sanity check is meant to be a quick way to gauge the health of codebase
# At the time of writing sanity check
# - runs the compilation (without unit tests)
# - runs a single key integration test.
thorg_dev.run_sanity_check(){
  local start_dir="${PWD:?}"

  cdi "${THORG_ROOT:?}"
  eai2 ./sanity_check.sh

  ei2 cd "${start_dir:?}"
}
export -f thorg_dev.run_sanity_check
