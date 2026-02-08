# Useful when tailing a file and we want to pipe the output to further commands
# for filtering or processing. This makes the tail not buffer the output.
tail_f_unbuffered(){
  stdbuf -oL tail -F "${@}"
}
export -f tail_f_unbuffered
