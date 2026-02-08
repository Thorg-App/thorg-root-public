thorg_dev.jenkins.open_log_dir_for_build_number(){
  local build_number="${1:?build_number eg 133}"

  local endpoint="$(jenkins.mac.get_endpoint)"


  # Example log holding URL:
  # https://jenkins.thorg.app/job/thorg-ci/139/execution/node/3/ws/.out/tmp/139/

  thorg.tools.chrome "${endpoint:?}/job/thorg-ci/${build_number:?}/execution/node/3/ws/.out/tmp/${build_number:?}/"
}

thorg_dev.jenkins.open_blue_ocean_for_build_number(){
  local build_number="${1:?build_number eg 133}"

  local endpoint="$(jenkins.mac.get_endpoint)"

  # Example blue ocean URL:
  # https://jenkins.thorg.app/blue/organizations/jenkins/thorg-ci/detail/thorg-ci/139/pipeline
  thorg.tools.chrome "https://jenkins.thorg.app/blue/organizations/jenkins/thorg-ci/detail/thorg-ci/${build_number:?}/pipeline"
}

# Opens relevant UI for build number
thorg_dev.jenkins.open_for_build_number(){
  local build_number="${1:?build_number eg 133}"

  ei2 thorg_dev.jenkins.open_log_dir_for_build_number "${build_number:?}"
  ei2 thorg_dev.jenkins.open_blue_ocean_for_build_number "${build_number:?}"
}
