#!/usr/bin/env bash

# Simple cache executor that caches function output based on current working directory
# Usage: memoize_by_pwd <function_name>
# # [function_args...] - are NOT yet supported.

memoize_by_pwd() {
  echo.func "${@}"

  local func_name="${1:?function name required}"
  shift
  local func_args=("${@}")

  args.throw.if_any_args "${@}" # right now arguments are not yet supported properly

  # Convert PWD to path-friendly format (replace / with _)
  local pwd_friendly
  pwd_friendly="${PWD//\//_}"
  # Remove leading underscore if present
  pwd_friendly="${pwd_friendly#_}"

  # Build cache file path
  local cache_dir="/tmp/memoize_by_pwd"
  local cache_file="${cache_dir}/${pwd_friendly}__func_${func_name}__STDOUT.txt"

  # Check if cache exists
  if [[ -f "${cache_file}" ]]; then
    # Output cached content to STDOUT
    cat "${cache_file}"

    # Log to STDERR that we used cache
    echo.log "Used cached result from cache_file=[${cache_file}]"
    return 0
  fi

  # Cache doesn't exist - create cache directory if needed
  mkdir -p "${cache_dir}"

  # Execute the function and cache the output
  if [[ ${#func_args[@]} -eq 0 ]]; then
    "${func_name}" | tee "${cache_file}"
  else
    "${func_name}" "${func_args[@]}" | tee "${cache_file}"
  fi

  local exit_code="${PIPESTATUS[0]}"

  if [[ ${exit_code} -ne 0 ]]; then
    # Remove failed cache file
    rm -f "${cache_file}"
    throw "Function [${func_name}] failed with exit code [${exit_code}]"
  fi

  echo.log "Cached result to [${cache_file}]"
  return 0
}
export -f memoize_by_pwd