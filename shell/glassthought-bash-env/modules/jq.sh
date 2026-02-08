# [JQ Buffering Issue](http://www.glassthought.com/notes/wo4vgllgpeio6qcvrutsxvy)
#
# https://stackoverflow.com/questions/3465619/how-to-make-output-stdout-stderr-of-any-shell-command-unbuffered
#
# Main use case is to use with commands that are producing output in real-time
# like `tail -F`
jq_unbuffered() {
    stdbuf -oL jq "$@"
}
export -f jq_unbuffered

jqu(){
  jq_unbuffered "$@"
}
export -f jqu
