_gradle_runTask_teeOut(){
  local task="${1:?}"
  local out_file="${2:?}"
  local gradle_cmd="./gradlew ${task:?}"

  echo.green "Running: ${gradle_cmd:?}"
  ${gradle_cmd:?} 2>&1 | tee "${out_file:?}"

  if [[ $(cat "${out_file:?}" | grep -o "BUILD FAILED") ]]; then
    echo.red "Build failed, while running ${gradle_cmd:?}. See ${out_file:?}"
    return 1
  fi
}
