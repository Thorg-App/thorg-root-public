if ! type tk &> /dev/null; then
  tk(){
    _ticket_script="${THORG_ROOT}"/submodules/ticket/ticket
    if [[ ! -f "${_ticket_script}" ]]
    then
    	echo "File [${_ticket_script}] does NOT exists."

    fi

    "${_ticket_script}" "${@}"
  }
  export -f tk
fi
