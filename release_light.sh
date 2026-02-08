#!/usr/bin/env bash
# __enable_bash_strict_mode__

# This is meant to be used after ./release.sh already ran in jenkins successfully
# and we are cutting a release candidate locally with lighter tests to verify
# things are sane.
#
# This should still include integration tests but can skip longer running tests
# like load and endurance tests. Load and endurance tests can push the machine
# and are more likely to trigger false negatives on local machines while
# other development is ongoing.
main() {
  # [ASGARD_LIGHT_RELEASE](thorg://notes/yhrvxgcjdxmv21mrgejpryt)
  # @AnchorPoint("anchor_point.bU6NbVzdP9WsSAY2yVKZ6jAS.E")
  export ASGARD_LIGHT_RELEASE="true"

  ${THORG_ROOT:?}/release.sh
  ${THORG_ROOT}/sanity_check.sh

  echo.green "DONE with ./release_light.sh at THORG_ROOT"
}

main "${@}"
