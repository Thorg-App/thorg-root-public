gt_alternatives(){
  if is_mac; then
    install_if_missing alternatives
    alternatives "${@}"
    return 0
  fi

  if is_linux; then
    # should already be installed on most Linux distros, but we can check.
    install_if_missing update-alternatives

    update-alternatives "${@}"
    return 0
  fi
}
export -f gt_alternatives
