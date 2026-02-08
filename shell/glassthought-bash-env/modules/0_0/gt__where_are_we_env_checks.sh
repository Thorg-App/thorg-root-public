# Be careful with rename of this file there could be references to it.
#
# -z: returns true when value is empty.
if [[ -z "${_defMarker_Gt__where_are_we_env_checks:-}" || "${_FORCE_SOURCE:-}" == "true" ]]; then
  _defMarker_Gt__where_are_we_env_checks=DEFINED

  is_linux(){
    # -n: return true when value is not empty.
    #
    # We are using caching as this operation can be called in loops and checking
    # env variable is over order of magnitude faster than calling uname and doing
    # string comparison.
    if [[ -n "${GT__OS_IS_LINUX}" ]]; then
      return "${GT__OS_IS_LINUX:?}"
    fi

    if [[ "$(uname)" == "Linux" ]]; then
      export GT__OS_IS_LINUX="${TRUE:?}"
    else
      export GT__OS_IS_LINUX="${FALSE:?}"
    fi

    return "${GT__OS_IS_LINUX:?}"
  }
  export -f is_linux

  is_in_docker(){
    if [[ -f /.dockerenv ]]; then
      return 0
    else
      return 1
    fi
  }
  export -f is_in_docker

  # This answers whether it is MAC-OS not if it's MAC hardware running Linux.
  is_mac(){
    # -n: return true when value is not empty.
    #
    # We are using caching as this operation can be called in loops and checking
    # env variable is over order of magnitude faster than calling uname and doing
    # string comparison.
    if [[ -n "${GT__OS_IS_MAC}" ]]; then
      return "${GT__OS_IS_MAC:?}"
    fi

    if [[ "$(uname)" == "Darwin" ]]; then
      export GT__OS_IS_MAC="${TRUE:?}"
    else
      export GT__OS_IS_MAC="${FALSE:?}"
    fi

    return "${GT__OS_IS_MAC:?}"
  }
  export -f is_mac

  is_under_claude_code() {
      if [[ "${CLAUDECODE:-}" == "1" ]]; then
          return 0  # true
      else
          return 1  # false
      fi
  }
  export -f is_under_claude_code

  is_under_ai_agent(){
    is_under_claude_code
  }
  export -f is_under_ai_agent

  # Returns true when current session is under Jenkins; false otherwise.
  #
  # [Is on jenkins In Shell Check](thorg://notes/13jikz7r6swifsxpg9lpef5)/ap.13jikz7r6sw
  is_under_jenkins(){
    # -n: return true when value is not empty.
    #
    # BUILD_NUMBER is set by Jenkins when running a job. Other env variable
    # like GPT suggested 'JENKINS_URL' did not work.
    if [[ -n "${BUILD_NUMBER:-}" ]]; then
      return "${TRUE:?}"
    fi
    return "${FALSE:?}"
  }
  export -f is_under_jenkins

  current_process_id(){
    # $$ will give the process id of the original shell when subshells are spawned using ()
    # Which will make a subshell show the same process id as their parent.
    # $BASHPID, on the other hand, will more reliably give the process id of the current
    # shell, which changes even in () spawned subshell.
    echo "$BASHPID"
  }
  export -f current_process_id
fi

