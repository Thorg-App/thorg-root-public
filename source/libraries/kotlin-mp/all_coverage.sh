main(){
  projects=$(./gradlew printProjects -q)

  for project in ${projects}; do
    ./single_coverage.sh "${project}"

    if [[ "$?" -ne 0 ]]; then
      local msg="Failed to run coverage for ${project}"
      echo.red "${msg}"
      asgard.say "${msg}"
      return 1;
    fi
  done

  echo "${color_green}Success${color_reset}: Finished running coverage. For projects:"
  echo "${projects}"
  asgard.say "Finished running coverage."
}
main
