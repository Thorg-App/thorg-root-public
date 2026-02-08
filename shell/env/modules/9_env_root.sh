_thorg_dev.env.set_THORG_ROOT_to_X(){
  local what_to_set_thorg_root="${1:?what_to_set_thorg_root}"

  if [[ ! -d "${what_to_set_thorg_root:?}" ]]; then
  	throw "Directory [${what_to_set_thorg_root:?}] does NOT exists."
  fi

  export THORG_ROOT="${what_to_set_thorg_root:?}"

  echo.bold "${color_green:?}THORG_ROOT=${THORG_ROOT:?}"
  # Run the environment set up function so that all common THORG_ENV variables are
  # setup to point to the new THORG_ROOT.
  eai2_quiet_if_in_agent th.check-for-required-env-variables-with-interrupt-and-set-additional
}
export -f _thorg_dev.env.set_THORG_ROOT_to_X