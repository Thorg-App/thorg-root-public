main(){
  # eai2_capture_out: to be nicer to agent token usage.
  eai2_capture_out ./gradlew buildKotlinMpSkipTests --parallel

  echo "${color_green}Success${color_reset}: Finished compilation of kotlin-mp projects"
}
main
