check_java_home_exists_for_version_or_abort(){
    local JAVA_NUM_VERSION=$1
    local JAVA_HOME_NAME="JAVA_${JAVA_NUM_VERSION}_HOME"
    if [[ -z ${!JAVA_HOME_NAME} ]]
    then
      echo.red "$JAVA_HOME_NAME is not set. Set it to point to directory which contains bin directory with java $JAVA_NUM_VERSION."
      return 1
    fi

    if [[ ! -f "${!JAVA_HOME_NAME}/bin/java" ]]
    then
    	echo.red "File ${JAVA_HOME_NAME}/bin/java (${JAVA_HOME_NAME}/bin/java) does NOT exist."
    	echo.red "We expect {$JAVA_HOME_NAME}/bin/java to exist and suspect that your ${JAVA_HOME_NAME} directory is not set correctly."
    	echo.red "More info: https://www.glassthought.com/notes/n0g01gkkd5jgi49wjoweb5s/"
      return 1
    fi
}


# Java 21 is now the primary version for all builds.
main(){
  check_java_home_exists_for_version_or_abort 21
}

main "${@}" || exit 1
