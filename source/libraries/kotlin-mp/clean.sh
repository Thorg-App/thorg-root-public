_clean_kotlin_mp(){
  echo "--------------------------------------------------------------------------------"
  echo "Cleaning kotlin-mp libraries by using ./gradlew clean"
  eai2 ./gradlew clean
}

mainImpl(){
  eai2 ./clean_home_dir_thorg_var_folder.sh
  eai2 _clean_kotlin_mp
}

main() {
  mainImpl

  if [ "$?" -eq 0 ]; then
    # Clean of kotlin-mp is now included as part of other builds and having
    # it say success prior to full script finishes is not the vision. The vision for
    # successful say is that you can get up from the computer and do something quickly
    # until your hear verbal confirmation.
    # [asgard_say](thorg://notes/mbbzwwrjv1ma104oyh5tseq)
    echo.green "Clean of kotlin-mp libraries was successful."
  else
    asgard.say "Clean of kotlin-mp libraries failed."

    return 1;
  fi
}

main || exit 1



