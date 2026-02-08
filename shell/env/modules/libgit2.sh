# http://localhost:7567/notes/mzyjzyyxsrj7pl9abcm861m/
#
thorg-root.libgit2.rebuild-for-mac(){
  th.cmake.install-if-missing-and-verify-version || return 1

  cd "$THORG_ROOT/third-party-repos/libgit2" || return 1

  rm -rf build

  mkdir build && cd build || return 1

  cmake ..
  cmake --build .

  echo.green "Successfully rebuilt libgit2 for MAC (Android will have a different build)"
}
export -f thorg-root.libgit2.rebuild-for-mac

thorg-root.libgit2.test(){

  if [ ! -d $THORG_ROOT/third-party-repos/libgit2/build ]
  then
  	echo "Directory $THORG_ROOT/third-party-repos/libgit2/build does NOT exists."
  	echo "Running rebuild for MAC"
  	thorg-root.libgit2.rebuild-for-mac || return 1
  fi

  cd "$THORG_ROOT/third-party-repos/libgit2/build" || return 1

  ctest -V
}
export -f thorg-root.libgit2.test
