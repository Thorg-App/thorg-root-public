package com.thorg.core.data.environment.directories

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.DirectoryImpl
import com.asgard.core.out.OutFactory
import com.asgard.git.GitIgnoreFile

/**
 * [$HOME/.thorg](thorg://notes/j6rpr6f0qolqvr0mrzffufj)
 *
 *  We are extending the Directory type for type safety and navigation. */
@AnchorPoint("anchor_point.VSX2nKopXDoWx1U2dzb4iIpE")
class HomeThorgDirectory(
  filePath: FilePath,
) : DirectoryImpl(filePath) {
  constructor(directory: Directory) : this(directory.path)

  val notUnderScm: NotUnderScmHomeDir =
    NotUnderScmHomeDir(this)

  /**
   * Ensures that the .gitignore file is configured in the home Thorg directory
   * to exclude the not-under-scm directory from version control.
   *
   * This method:
   * 1. Creates the directory structure if it doesn't exist
   * 2. Creates/updates the .gitignore file to include "not-under-scm/"
   *
   * This is a "defense in depth" feature to prevent accidental commits of logs
   * and temporary files, especially if a user initializes a git repository in
   * their home directory.
   *
   * @param outFactory Factory for creating structured logging instances
   */
  suspend fun ensureGitIgnoreConfigured(outFactory: OutFactory) {
    ensureDirectoriesExist()

    val gitIgnoreFile = GitIgnoreFile(this, outFactory)
    gitIgnoreFile.ensureEntryExists(
      // [Ignore Directory In All Subdirectories from .gitignore](http://www.glassthought.com/notes/9teh24yt54ogyp6y5pbai61)
      entry = "${NotUnderScmHomeDir.DIR_NAME}/",
      comment = "# Thorg-created gitignore entry to prevent accidental commits of [\$HOME/.thorg/not-under-scm](https://notes.thorg.app/notes/slpbh6ww5zpe8d8554j3dhh/) directory",
    )
  }

  /**
   * Ensures that the home Thorg directory and its subdirectories exist.
   * Creates them if they don't already exist.
   */
  private fun ensureDirectoriesExist() {
    // Creating the notUnderScm directory will also create parent directories (this directory)
    if (!notUnderScm.exists()) {
      notUnderScm.mkdirs()
    }
  }

  companion object {
    /** This is most handy to use when testing against our own workspace while our own
     *  thorg server is running against the workspace. */
    fun forCurrentUserTestsOnDesktop(): HomeThorgDirectory =
      HomeThorgDirectory(Directory.home().path.resolveStrictlyPrefixed(".thorg-tests"))

    fun forCurrentUserOnDesktop(): HomeThorgDirectory =
      HomeThorgDirectory(
        Directory.home().resolveDirectory(".thorg"),
      )
  }
}
