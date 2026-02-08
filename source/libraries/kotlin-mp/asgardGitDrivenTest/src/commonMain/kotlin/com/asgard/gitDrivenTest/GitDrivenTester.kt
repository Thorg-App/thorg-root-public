package com.asgard.gitDrivenTest

import com.asgard.AsgardEnvironment
import com.asgard.core.file.Directory
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.console.SimpleConsoleOutFactory
import com.asgard.git.LocalRepo
import com.asgard.git.LocalRepoFactory
import com.asgard.git.localRepoFactory

/**
 * To get instance of this method you can use [[gitDrivenTester]] method.
 *
 * --------------------------------------------------------------------------------
 *
 * Current implementation of [asgardGitDrivenTest](thorg://notes/2x1t9m3rln6x0te7rxvh48x) idea.
 *
 * At this time the implementation that is given by [[gitDrivenTester]] will use
 * [[tm.repos.thorg-submodule-test-data]] repository. You can find this repository
 * as submodule of thorg-root at $THORG_ROOT/submodules/thorg-submodule-test-data
 * Note when modifying 'thorg-submodule-test-data' use it's ./git.push.sh script to push data.
 *
 * To use GitDrivenTester find/create 2 commits in 'thorg-submodule-test-data':
 * - First commit that fits the starting scenario
 * - Second that fits the ending scenario
 *
 * Then in your test:
 * 1) Set the state of the repo to the starting scenario by using [[setStateToCommit]]
 * 2) Run your modification code.
 * 3) Validate that the state of the repo matches the ending scenario
 * by using [[validateStateMatchesCommit]]
 *
 * Usage of this approach should enable us to validate different scenarios with
 * much cheaper setup and easier management of the test data.
 *
 * Additionally, you can also use GitDriven tester to just set up the initial
 * scenario and validate that Thorg works as expected for this repository state.
 * */
// [asgardGitDrivenTest](thorg://notes/2x1t9m3rln6x0te7rxvh48x)
interface GitDrivenTester {
  val repo: LocalRepo

  suspend fun setStateToCommit(commitHash: String): GitDrivenTester

  suspend fun validateStateMatchesCommit(commitHash: String)

  /** Get the directory that this tester is using.
   *
   *  TODO: Refactor to be a 'val' instead of function.
   *  */
  fun repoDirectory(): Directory
}

/** @param reuseCopiedRepo when set to true instead of creating brand-new copy
 *  of test data repository it will re-use the copied test repo (to have speedy
 *  test execution).
 **  */
expect suspend fun gitDrivenTester(
  outFactory: OutFactory = SimpleConsoleOutFactory.standard(),
  reuseCopiedRepo: Boolean = true,
  rootTmpDir: String = AsgardEnvironment.filePathRoots.tmpDirRoot,
  localRepoFactory: LocalRepoFactory = localRepoFactory(outFactory),
  additionalTestFolderPrefix: String,
): GitDrivenTester
