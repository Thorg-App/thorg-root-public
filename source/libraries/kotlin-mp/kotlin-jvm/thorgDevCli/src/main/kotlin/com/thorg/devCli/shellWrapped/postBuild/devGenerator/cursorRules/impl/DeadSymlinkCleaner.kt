package com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules.impl

import com.asgard.core.file.File
import com.asgard.core.out.OutFactory
import com.thorg.devCli.DevCliFactory
import com.thorg.devCli.internal.env.ThorgDirectory
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.io.path.exists

/**
 * Removes symbolic links in cursor rules directories that point to files that no longer exist.
 */
interface DeadSymlinkCleaner {
  /**
   * Scans cursor rules directories for dead symlinks and removes them.
   *
   * @return List of files that were removed.
   */
  suspend fun cleanDeadCursorRulesSymlinks(): List<File>

  companion object {
    fun standard(outFactory: OutFactory = DevCliFactory.outFactory): DeadSymlinkCleaner = DeadSymlinkCleanerImpl(outFactory)
  }
}

private class DeadSymlinkCleanerImpl(
  outFactory: OutFactory,
) : DeadSymlinkCleaner {
  private val out = outFactory.getOutForClass(DeadSymlinkCleanerImpl::class)

  override suspend fun cleanDeadCursorRulesSymlinks(): List<File> {
    out.info("Cleaning up dead symlinks in cursor rules directories...")

    val cursorDirs = ThorgDirectory.cursorRules().allCursorRulesDirs()
    val removedFiles = mutableListOf<File>()

    cursorDirs.forEach { directory ->
      directory.listFiles().forEach { file ->
        val path = Paths.get(file.absoluteNormalizedPathStr)

        if (Files.isSymbolicLink(path)) {
          val targetPath = Files.readSymbolicLink(path)
          val resolvedPath =
            if (targetPath.isAbsolute) {
              targetPath
            } else {
              path.parent.resolve(targetPath)
            }

          if (!resolvedPath.exists()) {
            out.info("Removing dead symlink: $path -> $targetPath")
            Files.delete(path)
            removedFiles.add(file)
          }
        }
      }
    }

    return removedFiles
  }
}

/** Here for dev purposes, is NOT shell wrapped. */
suspend fun main(args: Array<String>) {
  DeadSymlinkCleaner.standard().cleanDeadCursorRulesSymlinks()
}
