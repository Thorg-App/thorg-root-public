package com.asgard.gitTestTools

import com.asgard.core.file.*
import com.asgard.platform.getTmpDirRoot
import com.asgard.core.testTools.out.ConsoleColor
import com.asgard.core.testTools.out.consoleOut
import com.asgard.core.util.UUIDFactory
import com.asgard.core.util.uuidFactory
import com.asgard.git.internal.asAsgardDirectory
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.storage.file.FileRepositoryBuilder
import org.eclipse.jgit.transport.URIish
import java.io.File

data class SetupTestRepositoryRequest(
  val path: String,
  val isLocal: Boolean,
  val remotePath: String? = null,
  /** When this is true the directory ([[path]]) will be deleted if it exists. */
  val recreate: Boolean,
)

data class TestRepoPair(
  val localRepo: Repository,
  val remoteRepo: Repository,
) {
  fun close() {
    localRepo.close()
    remoteRepo.close()
  }
}

class GitIntegTestRepoInitializer {
  fun setupEmptyTestRepoPairWithCommit(uuidFactory: UUIDFactory = uuidFactory()): TestRepoPair {
    val pair = setupEmptyTestRepoPair(uuidFactory)

    makeInitialCommit(pair.localRepo.asAsgardDirectory())

    buildGit(pair.localRepo.asAsgardDirectory()).push().call()

    return pair
  }

  fun setupEmptyTestRepoPair(uuidFactory: UUIDFactory = uuidFactory()): TestRepoPair {
    val uuid = uuidFactory.randomUUID()

    val tmpDir = getTmpDirRoot()
    val localPath = "$tmpDir/test-local-repo_$uuid"
    val remotePath = "$tmpDir/test-remote-repo_$uuid"

    val remoteRepo = setupRemoteRepoEmulation(remotePath)
    val localRepo = setupLocalRepo(localPath, remotePath)

    return TestRepoPair(localRepo, remoteRepo)
  }

  private fun setupLocalRepo(
    localPath: String,
    remotePath: String,
  ) = setupTestRepository(
    SetupTestRepositoryRequest(
      path = localPath,
      isLocal = true,
      remotePath = remotePath,
      recreate = true,
    ),
  )

  private fun setupRemoteRepoEmulation(remotePath: String) =
    setupTestRepository(
      SetupTestRepositoryRequest(
        path = remotePath,
        isLocal = false,
        recreate = true,
      ),
    )

  fun makeInitialCommit(directory: Directory) {
    // Create a dummy file, e.g., README.md
    val readme = File(directory.toJavaFile(), "README.md")
    if (!readme.exists()) {
      readme.createNewFile()
      readme.writeText("readme-contents-added-by-test-setup-to-create-first-git-commit-for-HEAD-to-exist\n")
    }

    val git = buildGit(directory)
    // Add the file to the index and commit it
    git.add().addFilepattern("README.md").call()
    git.commit().setMessage("Initial commit").call()
  }

  private fun buildGit(directory: Directory): Git = Git(buildRepository(directory))

  fun setupTestRepository(request: SetupTestRepositoryRequest): Repository {
    consoleOut().printlnColored("Setting up repository: $request", ConsoleColor.GREEN)
    println("Setting up repository: $request")

    val (path, isLocal, remotePath) = request

    val file = file(path)
    if (request.recreate) {
      consoleOut().printlnColored("Deleting existing repository at $file", ConsoleColor.YELLOW)
      file.delete()
    }

    val repoDir = file.toJavaFile()
    if (!repoDir.exists()) {
      repoDir.mkdirs()
    }

    val repo = buildRepository(path)

    if (isLocal) {
      repo.create()

      if (remotePath != null) {
        // Add remote named "origin"
        Git(repo)
          .remoteAdd()
          .setName("origin")
          .setUri(URIish(remotePath))
          .call()
      }
    } else {
      repo.create(true) // create a bare repository for remote
    }

    file.verifyExists()
    println("Repository setup complete for $request")
    println()

    return repo
  }

  private fun buildRepository(directory: Directory): Repository = buildRepository(directory.path.absoluteNormalizedPathStr)

  private fun buildRepository(path: String): Repository =
    FileRepositoryBuilder()
      .setGitDir(File(path, ".git"))
      .build()
}
