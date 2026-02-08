env.set.CLEAN_BUILD.true() {
  export CLEAN_BUILD=$TRUE_STR
}
export -f env.set.CLEAN_BUILD.true

env.set.CLEAN_BUILD.false() {
  export CLEAN_BUILD=$FALSE_STR
}
export -f env.set.CLEAN_BUILD.false
