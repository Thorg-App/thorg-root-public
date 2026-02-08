main() {
  eai2 ./clean.sh

  if is_under_jenkins; then
    # [Issue VSC Code Tests under Jenkins](thorg://notes/i0woyjvjhant0twngc8nyd9)
    eai2 ./build.sh

    # Now let's run the tests.
    eai2 npm run test_WithoutVSC_WithoutLoad
    eai2 npm run loadtest:core
    echo.log.yellow "Ran tests without VSC tests due to. See [Issue VSC Code Tests under Jenkins](thorg://notes/i0woyjvjhant0twngc8nyd9) for more info"
  else
    eai2 ./build.sh
    eai2 npm run test

  fi
}

main "${@}" || exit 1
