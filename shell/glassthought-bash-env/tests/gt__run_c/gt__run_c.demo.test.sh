test__gt__run_c__demo__basic_usage(){
  gt__run_c ${GT_BASH_ENV:?}/c/src/example/hello.c "arg1" "arg-2 with spaces"
}