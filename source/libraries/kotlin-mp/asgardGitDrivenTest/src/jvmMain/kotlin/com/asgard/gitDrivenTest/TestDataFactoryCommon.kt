package com.asgard.gitDrivenTest

import com.asgard.core.file.directory
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.processRunner.ProcessRunner
import com.asgard.core.util.env
import com.asgard.core.util.verify
import com.asgard.git.LocalRepo
import com.asgard.git.LocalRepoFactory
import com.asgard.testTools.TestPathMakerV2
import org.eclipse.jgit.lib.RepositoryBuilder
import kotlin.system.measureTimeMillis

private class TestSetupGitCloneUtil(
  val outFactory: OutFactory,
) {
  val out: Out = outFactory.getOutForClass(TestSetupGitCloneUtil::class)

  companion object {
    init {
      // Verify git is available at class load time.
      // Shell-based git clone is used instead of JGit due to JGit issues with submodule object resolution.
      // See [why-are-we-using-shell-in-some-tests](thorg://notes/h3xirtpxxmafpomm4oc5ci9)
      verifyGitAvailable()
    }

    private fun verifyGitAvailable() {
      try {
        val process = ProcessBuilder("git", "--version").start()
        val exitCode = process.waitFor()
        if (exitCode != 0) {
          throw IllegalStateException(
            "Git CLI returned non-zero exit code. " +
              "Git must be installed and available in PATH for git-driven tests.",
          )
        }
      } catch (e: java.io.IOException) {
        throw IllegalStateException(
          "Git CLI is not available in PATH. " +
            "Git must be installed and available in PATH for git-driven tests. " +
            "On Windows, ensure Git for Windows is installed and git.exe is in PATH.",
          e,
        )
      }
    }
  }

  /**
   * Clones a submodule from a local parent repository to a specified target
   * directory.
   *
   * This is needed when we need to clone from a submodule directory as we cannot just
   * directly clone from a submodule directory.
   * When we have a submodule such as $THORG_ROOT/submodules/thorg-submodule-test-data
   * its $THORG_ROOT/submodules/thorg-submodule-test-data/.git is a file and not a directory
   * with contents such as:
   * ```
   * gitdir: ../../.git/modules/submodules/thorg-submodule-test-data
   * ```
   * This method enables us to clone the submodule to a target directory, and handles
   * looking up the actual .git directory.
   *
   * @param parentRepoPath The path to the parent repository.
   * Example: "/usr/local/workplace/thorg-root"
   *
   * @param submoduleRepoPath The relative path to the submodule inside the parent repository.
   * Example: "submodules/thorg-submodule-test-data"
   *
   * @param cloneRepoPath The target directory where the submodule repository will be cloned.
   * Example: "/tmp/thorg-submodule-test-tmp-dir-<UUID>"
   */
  suspend fun cloneFromLocalSubmodule(
    parentRepoPath: String,
    submoduleRepoPath: String,
    cloneRepoPath: String,
  ) {
    out.info(
      "Cloning submodule from local parent repository to target directory. parentRepoPath=$parentRepoPath, submoduleRepoPath=$submoduleRepoPath, cloneRepoPath=$cloneRepoPath",
    )

    directory(cloneRepoPath)
      .verifyEmptyOrDoesNotExist("Target directory already exists with files")

    val actualGitDir = getActualGitDirForSubmodule(parentRepoPath, submoduleRepoPath)
    val sourceRepo = cloneSubmoduleToBareRepoAtNewTmpLocation(actualGitDir)

    cloneSourceRepoToTarget(sourceRepo, cloneRepoPath)

    // Clean up the temporary bare repository
    sourceRepo.deleteRecursively()

    out.info("Submodule cloned successfully to $cloneRepoPath")
  }

  private suspend fun cloneSourceRepoToTarget(
    sourceRepoPath: java.io.File,
    cloneRepoPath: String,
  ) {
    cloneToRepoUsingShell(sourceRepoPath.absolutePath, cloneRepoPath)
    println("Submodule repository cloned successfully to $cloneRepoPath")
  }

  /** [why-are-we-using-shell-in-some-tests](thorg://notes/h3xirtpxxmafpomm4oc5ci9) */
  suspend fun cloneToBareRepoUsingShell(
    actualGitDir: String,
    bareRepoPath: String,
  ) {
    // Canonicalize paths to resolve Windows 8.3 short names
    val canonicalGitDir = java.io.File(actualGitDir).canonicalPath
    val canonicalBareRepoPath = java.io.File(bareRepoPath).canonicalPath

    runGitClone(listOf("--bare"), canonicalGitDir, canonicalBareRepoPath)
    println("Submodule repository cloned to bare repository at $canonicalBareRepoPath")
  }

  /** [why-are-we-using-shell-in-some-tests](thorg://notes/h3xirtpxxmafpomm4oc5ci9) */
  suspend fun cloneToRepoUsingShell(
    actualGitDir: String,
    destPath: String,
  ) {
    // Canonicalize paths to resolve Windows 8.3 short names
    val canonicalGitDir = java.io.File(actualGitDir).canonicalPath
    val canonicalDestPath = java.io.File(destPath).canonicalPath

    runGitClone(emptyList(), canonicalGitDir, canonicalDestPath)
    println("Submodule repository cloned to $canonicalDestPath")
  }

  private suspend fun runGitClone(
    extraArgs: List<String>,
    sourcePath: String,
    destPath: String,
  ) {
    val command = listOf("git", "clone") + extraArgs + listOf(sourcePath, destPath)

    try {
      val result =
        ProcessRunner.standard(outFactory).runProcessV2(
          timeout = kotlin.time.Duration.parse("2m"),
          *command.toTypedArray(),
        )
      out.info("Git clone completed: stdout=${result.stdout}, stderr=${result.stderr}")
    } catch (e: com.asgard.core.processRunner.ProcessCommandFailedException) {
      // Re-throw with stderr included for debugging
      throw RuntimeException(
        "Git clone failed: command=$command, " +
          "exitCode=${e.result.exitCode}, " +
          "stdout=${e.result.stdout}, " +
          "stderr=${e.result.stderr}",
        e,
      )
    }
  }

  private suspend fun cloneSubmoduleToBareRepoAtNewTmpLocation(actualGitDir: java.io.File): java.io.File {
    // Create a temporary bare repository from the submodule
    val bareRepoPath = java.io.File.createTempFile("temp-bare-repo", ".git")
    bareRepoPath.delete() // Git clone requires the directory to not exist
    bareRepoPath.mkdir()

    cloneToBareRepoUsingShell(actualGitDir.absolutePath, bareRepoPath.absolutePath)

    println("Submodule repository cloned to bare repository at ${bareRepoPath.absolutePath}")

    return bareRepoPath
  }

  private fun getActualGitDirForSubmodule(
    parentRepoPath: String,
    submoduleRepoPath: String,
  ): java.io.File {
    // Open the parent repository
    val parentRepo =
      RepositoryBuilder()
        .setGitDir(java.io.File("$parentRepoPath/.git"))
        .readEnvironment()
        .findGitDir()
        .build()

    // Get the local path of the submodule from the parent repository
    val submoduleDir = java.io.File(parentRepo.workTree, submoduleRepoPath)
    verify(
      submoduleDir.exists(),
      "Submodule path not found: ${submoduleDir.absolutePath}",
    )

    // Read the .git file in the submodule directory to find the actual .git directory
    val submoduleGitFile = java.io.File(submoduleDir, ".git")
    verify(
      submoduleGitFile.exists(),
      ".git file not found in the submodule directory: ${submoduleGitFile.absolutePath}",
    )

    val submoduleGitPath =
      submoduleGitFile
        .readText()
        .trim()
        .removePrefix("gitdir: ")
        .trim()
    val actualGitDir = java.io.File(submoduleDir, submoduleGitPath).canonicalFile
    verify(
      actualGitDir.exists(),
      "Actual .git directory not found: ${actualGitDir.absolutePath}",
    )
    return actualGitDir
  }
}

class TestDataFactoryCommon(
  private val localRepoFactory: LocalRepoFactory,
  private val testPathMakerV2: TestPathMakerV2 = TestPathMakerV2(),
  private val outFactory: OutFactory,
) : TestDataFactory {
  private val out: Out = outFactory.getOutForClass(TestDataFactoryCommon::class)

  /** Refer to [[TestDataFactory.getSubmoduleTestDataAsNewTmpDir]] doc */
  override suspend fun getSubmoduleTestDataAsNewTmpDir(additionalTestFolderPrefix: String): LocalRepo {
    // Trying to copy the submodule didn't work, so we will approach it by cloning the
    // submodule towards temp directory.

    val tmpDir = testPathMakerV2.getBrandNewFolderInTmpDir("git_submodule_copied_test_data__${additionalTestFolderPrefix}__")

    out.info("Cloning submodule test data to tmp dir: ${tmpDir.path}")

    val timeTaken =
      measureTimeMillis {
        TestSetupGitCloneUtil(outFactory).cloneFromLocalSubmodule(
          env("THORG_ROOT"),
          "submodules/thorg-submodule-test-data",
          tmpDir.absoluteNormalizedPathStr,
        )
      }
    println("Time taken $timeTaken ms, to clone submodule for GIT DRIVEN TEST")

    tmpDir.verifyExists()
    verify(tmpDir.listFiles().isNotEmpty(), "${tmpDir.path} is empty")

    out.info("Copied test data source directory to tmp dir: ${tmpDir.path}")

    return localRepoFactory.openLocalRepo(tmpDir)
  }
}
