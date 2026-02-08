package com.thorg.testsetup.extensions

import com.asgard.testTools.TestPathMakerV2
import com.asgard.testTools.file.unpath
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory

/**
 * This creates a stable "home" directory for tests so if a test is started with the
 * same workspace it will have the same home directory.
 *
 * We want to create separate home directory for test workspaces so that the data
 * such as [Visit History](thorg://notes/8ibs0piy6rnlh33tewcgoby) is separate per
 * test workspace.
 * */
fun HomeThorgDirectory.Companion.forTestWorkspace(workspaceDirectory: DirectoryWorkspace): HomeThorgDirectory =
  HomeThorgDirectory(
    TestPathMakerV2.instance().getFolderInTmpDir(
      "HOME_for_ws__" + workspaceDirectory.path.unpath(),
    ),
  )
