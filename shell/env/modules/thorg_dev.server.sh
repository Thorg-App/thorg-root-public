# Place to put functions that are specific to development of thorg_server.

thorg_dev.server.run.default(){
  ei2 cd "${THORG_KOTLIN_JVM_ROOT}/thorgServer"

  ei2 ./run.sh
}

# [port: 9289 (submodule test data port)](thorg://notes/1ypz2ilm72c8inq7h0sr81f)
# [Thorg Submodule Test Data](thorg://notes/tzlq9q5u5ve1ndzctyjg7do)
thorg_dev.server.run.test_data(){
  ei2 cd "${THORG_KOTLIN_JVM_ROOT}/thorgServer"

  ei2 ./run_server_against_submodule_test_data.sh
}

_echo_reminder_on_THORG_SERVER_PORT_port_change(){
  echo.log "Reminder: this will not affect any currently running instances of thorg server. This should affect  new scripts that you run in this terminal and any new instances of thorg-server that you start."
}

_thorg_dev.server.set.THORG_SERVER_PORT(){
  local port="${1:?port}"

  _echo_reminder_on_THORG_SERVER_PORT_port_change

  export THORG_SERVER_PORT="${port:?}"
  # Set the micronaut server port to the same value as thorg server port,
  # so that when we run the server from IntelliJ the port is respected.
  export MICRONAUT_SERVER_PORT="${port:?}"
}

# [Default Thorg server port: 7567](thorg://notes/dug20uvoey7v436pjrjj43n)
thorg_dev.server.set.THORG_SERVER_PORT.7567_default(){
  _thorg_dev.server.set.THORG_SERVER_PORT "7567"
}

# [port: 9289 (submodule test data port)](thorg://notes/1ypz2ilm72c8inq7h0sr81f)
thorg_dev.server.set.THORG_SERVER_PORT.9289_test_data(){
  _thorg_dev.server.set.THORG_SERVER_PORT "9289"
}
