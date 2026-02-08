package com.asgard.git.internal

import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath
import com.asgard.core.file.directory
import com.asgard.core.file.impl.FilePathFactory
import com.asgard.core.file.impl.FilePathImpl
import org.eclipse.jgit.lib.AnyObjectId
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.submodule.SubmoduleWalk

fun Repository.resolveGitHEADorThrow(): AnyObjectId =
  this.resolve("HEAD")
    ?: throw IllegalStateException("Failed to resolve HEAD")

/**
 * Extension function to the [Repository] class that retrieves all submodule
 * paths present within the given repository. (relative paths are returned).
 */
fun Repository.getRelativeSubmodulesPaths(): List<String> {
  val submodules = mutableListOf<String>()

  SubmoduleWalk.forIndex(this).use { walk ->
    while (walk.next()) {
      submodules.add(walk.path)
    }
  }

  return submodules
}

fun Repository.getSubmodulePaths(): List<FilePath> {
  val repoPath = this.getPath()

  return getRelativeSubmodulesPaths().map {
    FilePathFactory.addToPath(repoPath, it)
  }
}

/**
 * Extension function to the [Repository] class to obtain the absolute path to the root
 * directory of the repository.
 */
fun Repository.getPath(): FilePath = FilePathImpl(this.workTree.absolutePath)

fun Repository.asAsgardDirectory(): Directory = directory(this.getPath())
