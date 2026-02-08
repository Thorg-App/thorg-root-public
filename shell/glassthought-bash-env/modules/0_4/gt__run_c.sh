# Run C programs with on-demand compilation.
#
# Returns (exit codes):
#  0 - true/success
#  1 - false.
#  Throws on errors.
#
# Allowed return codes from C program (that will be passed upwards):
#   0: success/true
#   10: false, should not throw. (we aren't using 1 as compilation errors also use 1)
#      NOTE: 10 from C will get REMAPPED to 1 coming out of this function as bash often uses 1 for false.
#   Other return codes from C (including 1 out of C): will 'throw'.
#
# This function is quite fast for [gt__run_c ${GT_BASH_ENV:?}/c/src/example/hello.c]:
# - with compilation it is running sub 100 millis
# - post compilation it is running sub 10 millis
#
# 💡Notes on usage: prefer bash to this.
#    For simple method calls prefer BASH.
#      Will often run faster as doesnt require process spawn)
#    For complex logic, prefer Python.
#      Will be much more easier to maintain.
#    Use this when you need particular system API access that you cannot get in bash.
#
# Usage: gt__run_c <file.c> [args...]
gt__run_c() {
    # echo.func "${@}"

    # Show help if requested
    if [[ "$1" == *help ]] || [[ -z "$1" ]]; then
        echo "Usage: gt__run_c <file.c> [args...]"
        echo "Compiles and runs C programs with automatic on-demand compilation."
        echo ""
        echo "The binary is created in .out/ subdirectory: func.c -> .out/func.out"
        echo "Compilation only occurs if the binary doesn't exist or source is newer."
        return 0
    fi

    local source_file="${1:?Source file is required}"
    shift  # Remove first argument, rest are program arguments

    # Validate source file exists
    [[ -f "$source_file" ]] || throw "Source file '${source_file}' not found."

    # Validate it's a .c file
    [[ "$source_file" == *.c ]] || throw "File must have .c extension."

    # Ensure gcc is installed
    install_if_missing gcc || throw "Failed to ensure gcc is installed."

    # Determine binary path: func.c -> .out/func.out
    local source_dir
    local source_basename

    put__dirname source_dir "${source_file}"
    put__basename source_basename "${source_file}"

    local out_dir="${source_dir}/.out"
    local binary_file="${out_dir}/${source_basename%.c}.out"

    # Create .out directory if it doesn't exist
    if [[ ! -d "$out_dir" ]]; then
        echo.log "Creating output directory: ${out_dir}"
        mkdir -p "${out_dir}" || throw "Failed to create directory: ${out_dir}"
    fi

    # Check if compilation is needed
    local needs_compile=false

    if [[ ! -f "$binary_file" ]]; then
        needs_compile=true
        echo.log "Binary not found. Compiling ${source_file}..."
    elif [[ "$source_file" -nt "$binary_file" ]]; then
        needs_compile=true
        echo.log "Source is newer. Recompiling ${source_file}..."
    fi

    # Compile if needed
    if [[ "$needs_compile" == true ]]; then
      gcc_cmd=(gcc -Wall -O2 "${source_file}" -o "${binary_file}")

      echo.log "> ${gcc_cmd[*]}"
      put__now_millis before_compile
      "${gcc_cmd[@]}" >&2 || {
        throw "Failed to run [${gcc_cmd[@]}]"
      }

      put__now_millis after_compile

      echo.log "Compilation successful: ${binary_file}, took $((after_compile - before_compile)) ms"
    fi

    put__now_millis before_run_millis

    # Run the binary with forwarded arguments
    # Note: C program's exit code is preserved; non-zero doesn't mean failure to run
    "${binary_file}" "$@"
    local exit_code=$?

    put__now_millis after_run_millis

    # [Argument Display with ${*@Q}](http://www.glassthought.com/notes/ydphlsbnwfhuh0h2n0dq2j8)
    # echo.log "Ran [${binary_file} ${*@Q}][exit_code:${exit_code}][elapsed: $((after_run_millis - before_run_millis)) ms]"

    __gt__run_c__throw_if_not_0_or_10 "$exit_code" "$binary_file" "${@}"

    # Return the C program's exit code, with 10 remapped to 1
    [[ $exit_code -eq 10 ]] && exit_code=1
    return $exit_code
}
export -f gt__run_c

# Check if exit code is a valid boolean return (0 or 1)
#
# Usage: __gt__run_c__throw_if_not_0_or_10 <exit_code> <binary_path> [args...]
#
# For C programs that return boolean-like values:
#   0 = true/success condition
#   1 = false/alternate condition
#   Any other value = error
#
# Throws an error if exit code is not 0 or 1.
__gt__run_c__throw_if_not_0_or_10() {
    local exit_code="${1:?Exit code is required}"
    local binary_file="${2:?Binary path is required}"
    shift 2  # Remove exit_code and binary_file, rest are program arguments

    # Allow 0 and 1 as valid returns
    if [[ "$exit_code" -eq 0 ]] || [[ "$exit_code" -eq 10 ]]; then
        return 0
    fi

    # Any other exit code is an error
    # Format arguments for error message
    local args_str=""
    if [[ $# -gt 0 ]]; then
        args_str=" with args: [${*@Q}]"
    fi

    throw "C program returned unexpected exit code [${exit_code}]: ${binary_file}${args_str} (expected 0 or 1)"
}
export -f __gt__run_c__throw_if_not_0_or_10