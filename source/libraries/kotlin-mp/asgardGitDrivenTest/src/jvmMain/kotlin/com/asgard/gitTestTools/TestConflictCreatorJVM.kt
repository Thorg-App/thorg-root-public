package com.asgard.gitTestTools

import com.asgard.core.extensions.splitLines
import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.file.impl.listDirectories
import com.asgard.core.file.impl.up
import com.asgard.core.testTools.out.ConsoleColor
import com.asgard.core.testTools.out.consoleOut
import com.asgard.core.util.verify
import com.asgard.git.Constants
import kotlinx.coroutines.CancellationException
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.MergeResult
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.merge.MergeStrategy
import java.io.File

@Suppress("UNREACHABLE_CODE")
actual class TestConflictCreator {
  actual companion object {
    actual fun generateConflictFilesInAllSubdirectories(dirWithWhenFolders: Directory) {
      dirWithWhenFolders
        .listDirectories()
        .forEach { directory ->

          consoleOut().printlnColored(
            "Generating test data for $directory",
            ConsoleColor.BLUE,
          )
          val textWithRandomTheirsHash =
            generateConflictFileContent(
              ours = directory.resolve("ours.md").readText(),
              theirs = directory.resolve("theirs.md").readText(),
            )

          val theirsHash =
            textWithRandomTheirsHash
              .splitLines()
              .filter { it.contains(Constants.GitConflictMarkers.CONFLICT_END) }
              .distinct()
              .singleOrNull()
              ?.removePrefix(Constants.GitConflictMarkers.CONFLICT_END)
              ?.trim()

          directory.resolve("conflict.md").writeText(
            if (theirsHash != null) {
              textWithRandomTheirsHash.replace(theirsHash, "their_hash_value")
            } else {
              textWithRandomTheirsHash
            },
          )
        }
    }

    actual fun generateConflictFileContent(
      ours: String,
      theirs: String,
    ): String {
      val repoInitializer = GitIntegTestRepoInitializer()

      val testRepoPair = repoInitializer.setupEmptyTestRepoPair()

      // Simulate remote changes
      overwriteAndCommitFileInRepo(
        testRepoPair.remoteRepo,
        "my-file.md",
        theirs,
      )

      // Simulate local changes
      overwriteAndCommitFileInRepo(
        testRepoPair.localRepo,
        "my-file.md",
        ours,
      )

      // Fetch changes from remote
      val localGit = Git(testRepoPair.localRepo)
      localGit
        .fetch()
        .setRemote("origin")
        .call()

      var res: String
      try {
        res = generateConflictContent(localGit)
      } catch (e: CancellationException) {
        throw e
      } catch (exc: Exception) {
        throw Exception("Failed to generate conflict content. content1: $ours, content2: $theirs", exc)
      }

      testRepoPair.close()

      return res
    }

    private fun generateConflictContent(localGit: Git): String {
      val mergeResult =
        localGit
          .merge()
          .include(localGit.repository.resolve("refs/remotes/origin/master"))
          .setStrategy(MergeStrategy.RECURSIVE)
          .call()

      if (mergeResult.mergeStatus == MergeResult.MergeStatus.CONFLICTING) {
        verify(
          mergeResult.conflicts != null,
          "mergeResult.conflicts != null",
        )
        verify(
          mergeResult.conflicts.size == 1,
          "mergeResult.conflicts.size == 1",
        )

        val content =
          mergeResult.conflicts.keys
            .map { filePath ->
              val file = File(localGit.repository.workTree, filePath)

              file.readText()
            }.first()

        return content
      } else if (mergeResult.mergeStatus == MergeResult.MergeStatus.ALREADY_UP_TO_DATE ||
        mergeResult.mergeStatus.isSuccessful
      ) {
        return directory(localGit.repository.directory.toString())
          .up()
          .resolve("my-file.md")
          .readText()
      } else {
        throw Exception("Merge expected to conflicting: ${mergeResult.mergeStatus}")
      }
    }

    private fun overwriteAndCommitFileInRepo(
      repo: Repository,
      fileName: String,
      content: String,
    ) {
      // Create a Git object from the repository
      val git = Git(repo)

      // Create or update the file in the repository's working directory
      val file = File(repo.directory.parentFile, fileName)
      file.writeText(content)

      // Add the file to the Git index
      git.add().addFilepattern(fileName).call()

      // Commit the changes
      git.commit().setMessage("Update $fileName").call()

      consoleOut().printlnColored(
        "Committed $fileName to ${repo.directory}",
        ConsoleColor.BLUE,
      )
      println("With content:")
      println("```")
      println(content)
      println("```")
      println()
    }
  }
}
