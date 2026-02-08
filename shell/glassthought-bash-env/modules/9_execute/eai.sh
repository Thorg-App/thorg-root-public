if ! type eai &> /dev/null; then
  eai(){
    throw "use eai2 instead"
  }
  export -f eai
fi

# esi
if ! type esi &> /dev/null; then
  esi(){
    throw "use esi2 instead"
  }
  export -f esi
fi

# ei
if ! type ei &> /dev/null; then
  ei(){
    throw "use ei2 instead"
  }
  export -f ei
fi

# execute_or_interrupt
if ! type execute_or_interrupt &> /dev/null; then
  execute_or_interrupt(){
    throw "use eai2 instead"
  }
  export -f execute_or_interrupt
fi


# execute_announce
if ! type execute_announce &> /dev/null; then
  execute_announce(){
    throw "use ea2 instead"
  }
  export -f execute_announce
fi