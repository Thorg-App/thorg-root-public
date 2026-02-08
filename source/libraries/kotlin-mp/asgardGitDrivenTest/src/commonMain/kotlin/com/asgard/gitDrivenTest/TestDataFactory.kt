package com.asgard.gitDrivenTest

import com.asgard.git.LocalRepo

interface TestDataFactory {
  /**
   * Copies the thorg-root/submodules/thorg-submodule-test-data
   * Note:[[tm.repos.thorg-submodule-test-data]] test data to new temporary
   * directory and gives that tmp directory as local repo object.
   *
   * Modifying the repo locally is safe. However, push operations on the copied repo
   * should be avoided since that will modify the actual central data.
   *
   * This hand out should be fast since it's doing a local file copy and not cloning
   * the repository from source. It also makes it so your tests can modify this
   * temporary directory without affecting the state of the test data for other tests.
   *
   * @param additionalTestFolderPrefix A prefix to add to the temporary directory name so
   * that directory is easier to tie back to the test that used it.
   *  */
  suspend fun getSubmoduleTestDataAsNewTmpDir(additionalTestFolderPrefix: String): LocalRepo
}
