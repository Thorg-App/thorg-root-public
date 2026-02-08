# [thorg-url (POC)](thorg://notes/njqp2y6jtjd83fm20rbta9w)

# @AnchorPoint("anchor_point.fV8GZa8peBf6DY29ke8RjBW1")
main() {
  eai2 "${THORG_ROOT:?}"/source/poc/thorg_url/impl/install/install_thorg_handler_into_bin.sh
  eai2 "${THORG_ROOT:?}"/source/poc/thorg_url/impl/install/reinstall_apple_script_as_app.sh

  echo.green "Installation thorg:// URL handler is complete!"
  echo "Test with ${color_green:?}open thorg://notes/njqp2y6jtjd83fm20rbta9w${color_reset:?}"
}

main "${@}" || exit 1
