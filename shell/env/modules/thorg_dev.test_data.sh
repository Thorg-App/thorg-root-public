thorg_dev.test_data.open_in_new_instance_of_vscode(){
  # [Thorg Submodule Test Data](thorg://notes/tzlq9q5u5ve1ndzctyjg7do)
  thorg_dev.open_in_vs_code_new_window "${THORG_TEST_DATA:?}/dendron.code-workspace"
}

thorg_dev.test_data.cd(){
  ei2 cd "${THORG_TEST_DATA:?}"
}

# Use case to be able to easily run thorg-server against our test data submodule.
#
# Why separate clone?: Just pointing to the submodule test directory does not work
# as ThorgKernel currently fails due to it being a submodule and not having
# regular .git metadata. Hence, we make a separate copy of test data in /tmp directory.
thorg_dev.test_data.checkout_test_data_in_tmp_dir_set_as_THORG_WORKSPACE_DIR(){
  target_dir="/tmp/thorg-submodule-test-data"

  if [[ ! -d "${target_dir}" ]]; then
    eai2 git clone git@gitlab.com:vintrin/thorg-submodule-test-data.git "${target_dir:?}"
  fi

  ei2 cd "${target_dir:?}"
  ei2 git.is_clean "${target_dir:?}"

  ei2 git checkout thorg-vault-private
  ei2 git pull origin

  export THORG_WORKSPACE_DIR="${target_dir:?}"
}
