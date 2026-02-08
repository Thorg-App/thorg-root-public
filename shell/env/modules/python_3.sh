th.print_error_message_if_python_version_not_3() {
  local python_version
  python_version="$(python --version 2>&1)"
  if ! echo "${python_version}" | grep -q "Python 3"; then
    echo.yellow "Python version is not 3."
    echo "Python version is: ${python_version}"
    echo "Please install a version of python3 and or set to active version."
    echo "If you are using pyenv, you can do so by running: "
    echo "> pyenv install pypy3.9-7.3.11"
    echo "> pyenv global pypy3.9-7.3.11"
    echo "Or, find another version to install by running: "
    echo "> pyenv install --list"
    return 1
  fi
}
export -f th.print_error_message_if_python_version_not_3

# We only use python 3 for dendron note publishing locally (which we haven't been using)
# so for now removing the warning about python version.
# th.print_error_message_if_python_version_not_3
