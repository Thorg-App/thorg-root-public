copy_announce() {
  if [ $# -eq 0 ]; then
    local toCopy="$(cat)"
  else
    local toCopy="$*"
  fi

  local clipboard_cmd=""
  
  if is_mac; then
    if [ -x "$(command -v pbcopy)" ]; then
      clipboard_cmd="pbcopy"
    fi
  elif is_linux; then
    if [ -x "$(command -v xclip)" ]; then
      clipboard_cmd="xclip -selection clipboard"
    fi
  fi

  if [ -n "$clipboard_cmd" ]; then
    echo "$toCopy" | $clipboard_cmd

    ## if a single line
    if [[ "$toCopy" == *$'\n'* ]]; then
      echo "copied to clipboard:"
      echo.cyan "$toCopy"
    else
      echo -n "copied to clipboard: "
      echo.cyan "$toCopy"
    fi
  else
    echo.red "copy_announce no-op: nothing copied to clipboard (pbcopy/xclip command is missing)"
    echo "Wanted to copy:"
    echo.yellow "$toCopy"
  fi
}
export -f copy_announce
