function_chain() {
  local counter=2
  local functionChain="${FUNCNAME[1]}"

  # Add file and line number for the immediate caller if available
  if [[ -n "${BASH_SOURCE[1]}" && "${BASH_SOURCE[1]}" == *.sh ]]; then
    local filename=$(basename "${BASH_SOURCE[1]}")
    functionChain="${functionChain} (${filename}:${BASH_LINENO[0]})"
  fi

  until [[ -z "${FUNCNAME[$counter]:-}" ]]; do
    local func_info="${FUNCNAME[$counter]}:${BASH_LINENO[$((counter - 1))]}"

    # Add filename if available and ends with .sh
    if [[ -n "${BASH_SOURCE[$counter]}" && "${BASH_SOURCE[$counter]}" == *.sh ]]; then
      local filename=$(basename "${BASH_SOURCE[$counter]}")
      func_info="${func_info} (${filename})"
    fi

    functionChain=$(echo "${func_info}-->${functionChain}")
    let counter+=1
  done

  echo "[${functionChain}]"
}
export -f function_chain