# Determines if input is being piped into the function.
#
# ### Returns
# 0 - when input is being piped in.
# 1 - when input is not being piped into the command.
#
# ### Examples of 'piped into':
# ```
# cat file | is_piped_in - data flows through a pipe
# is_piped_in < file - data flows from a file
# ```
#
# ### Behavior:
# Does NOT eat any of the piped in input, only determines
# whether input is being piped in.
#
# ⚠️ Limitations as of now, will have false positive as is_piped_in->TRUE when
#    commands are running in parallel under GNU [parallel] command.
#
# ⚠️ Limitation: will trigger if we are under pipe context as follows:
# ```bash
# foo() {
#   echo "FOO: 1=${1}"
#   is_piped_in && echo "IS-PIPED-IN-IS-TRUE"
# }
# main() {
#  echo "arg 1 val" | apply foo
# }
# main "${@}"
# ```
is_piped_in() {
  gt__run_c ${GT_BASH_ENV:?}/c/src/io/is_piped_in.c
}
export -f is_piped_in
