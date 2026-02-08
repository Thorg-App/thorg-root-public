main() {
  asgard.build.should_skip_tests || {
    echo.dim "Running check for misplaced kotlin files..."

    # shellcheck disable=SC2155
    local offending_files=$(find -L "${THORG_KOTLIN_MP_ROOT:?}" -type f -path '*/java/*' -name '*.kt')

    # -n: return true when value is not empty.
    if [ -n "$offending_files" ]; then
        echo.red "Kotlin files found in /java/ paths:"
        echo.yellow "$offending_files"

        throw "Kotlin files found in /java/ paths (see above)."
    else
        echo.dim "Success: No Kotlin files found in /java/ paths"
        echo ""
    fi
  }
}

main "${@}" || exit 1
