throw__must_be_called_from_pipe(){
  throw "This function must be called from pipe."
}
export -f throw__must_be_called_from_pipe

throw__not_implemented(){
  throw "Not implemented"
}
export -f throw__not_implemented
