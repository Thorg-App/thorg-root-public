th.cmake.install-if-missing-and-verify-version(){
  if ! [ -x "$(command -v cmake)" ]; then
    brew install cmake || return 1
  fi

  local cmake_version
  cmake_version="$(cmake --version 2>&1)"
  if ! echo "${cmake_version}" | grep -q "cmake version 3"; then
    # The libgit2 library is built using CMake (version 2.8 or newer)
    # on all platforms. - https://github.com/libgit2/libgit2#using-libgit2
    # Brew installs CMake version 3.X.X by default, which is said to be compatible
    # with libgit2.
    echo "CMake version is not 'cmake version 3'."
    echo "CMake version is: ${cmake_version}"
    echo "Please install a version of cmake and or set to active version."
    return 1
  fi
}
export -f th.cmake.install-if-missing-and-verify-version
