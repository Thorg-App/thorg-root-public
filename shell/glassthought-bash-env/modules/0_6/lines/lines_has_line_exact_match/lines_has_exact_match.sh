_lines.has_exact_match.or_throw(){
    local lines="$1"
    local search_line="$2"

  _lines.has_exact_match "${lines}" "${search_line}" || throw "No exact match for line:=[${search_line}] in lines=[${lines}]."
}
export -f _lines.has_exact_match.or_throw

# Piped in lines are checked against exact mathc.
lines.has_exact_match() {
  throw.if_not_piped
  install_if_missing ripgrep rg

  [[ $# -eq 1 ]] || throw "Error: requires exactly one argument"
  [[ -n "$1" ]] || throw "Error: target line cannot be empty"

  # Use ripgrep with fixed strings and line matching
  rg -qxF -- "$1"
}
export -f lines.has_exact_match

_lines.has_exact_match() {
  throw.if_piped_in
  install_if_missing ripgrep rg

  [[ $# -eq 2 ]] || throw "Error: requires exactly two arguments"

  local lines="$1"
  local search_line="$2"

  [[ -n "$search_line" ]] || throw "Error: target line cannot be empty"


  # Use ripgrep with fixed strings and line matching
  rg -qxF -- "$search_line" <<< "$lines"
}
export -f _lines.has_exact_match