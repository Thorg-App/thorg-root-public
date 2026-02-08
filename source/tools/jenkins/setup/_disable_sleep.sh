#!/usr/bin/env bash

main() {
  if is_mac; then
    sudo pmset -a sleep 0
    sudo pmset -a disksleep 0
    sudo pmset -a displaysleep 0
    sudo pmset -a powernap 0
  elif is_linux; then
    # Disable sleep/suspend via systemd
    sudo systemctl mask sleep.target suspend.target hibernate.target hybrid-sleep.target

    # If using GNOME, also disable via gsettings
    if command -v gsettings &>/dev/null; then
      gsettings set org.gnome.settings-daemon.plugins.power sleep-inactive-ac-type 'nothing'
      gsettings set org.gnome.settings-daemon.plugins.power sleep-inactive-battery-type 'nothing'
    fi
  fi
}

main "${@}"