package com.asgard.git.internal.localrepo

import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.Directory
import com.asgard.core.file.toJavaFile
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.asgard.testTools.testPathMaker
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.eclipse.jgit.api.Git
import java.io.File

/**
 * Integration tests for [LocalRepo.listTrackedFiles].
 *
 * These tests programmatically create git repositories using JGit directly
 * to verify all behaviors of listTrackedFiles().
 *
 * Note: When a submodule is added to a repo, a `.gitmodules` file is automatically
 * created and tracked. Tests account for this by including .gitmodules in expected counts.
 */
@OptIn(ExperimentalKotest::class)
class ListTrackedFilesJVMIntegTest : AsgardDescribeSpec({

  describe("listTrackedFiles").config(enabledIf = { isIntegTestEnabled() }) {

    val localRepoFactory = localRepoTestFactory()

    // --- Scenario 1: Basic file listing ---
    describe("GIVEN repo with tracked files and no submodules") {
      val repoDir = createRepoWithTrackedFiles(
        prefix = "basic-repo",
        files = listOf("a.txt", "dir/b.txt"),
      )

      val localRepo = localRepoFactory.openLocalRepo(repoDir)

      describe("WHEN listTrackedFiles(withSubmoduleFiles = false) is called") {
        val trackedFiles = localRepo.listTrackedFiles(withSubmoduleFiles = false)

        it("THEN returns exactly 2 paths") {
          trackedFiles shouldHaveSize 2
        }

        it("THEN returns path ending with a.txt") {
          trackedFiles.any { it.absoluteNormalizedPathStr.endsWith("a.txt") } shouldBe true
        }

        it("THEN returns path ending with dir/b.txt") {
          trackedFiles.any { it.absoluteNormalizedPathStr.endsWith("dir/b.txt") } shouldBe true
        }

        it("THEN all paths are absolute") {
          trackedFiles.all { it.isAbsolute } shouldBe true
        }
      }
    }

    // --- Scenario 2: Empty repo ---
    describe("GIVEN empty repo with no commits") {
      val repoDir = createEmptyRepo(prefix = "empty-repo")

      val localRepo = localRepoFactory.openLocalRepo(repoDir)

      describe("WHEN listTrackedFiles(withSubmoduleFiles = false) is called") {
        val trackedFiles = localRepo.listTrackedFiles(withSubmoduleFiles = false)

        it("THEN returns empty list") {
          trackedFiles.shouldBeEmpty()
        }
      }
    }

    // --- Scenarios 3 & 4: Submodule with flag variations ---
    describe("GIVEN parent repo with single initialized submodule") {
      // Create child repo (will become submodule)
      val childRepoDir = createRepoWithTrackedFiles(
        prefix = "child-repo",
        files = listOf("child.txt"),
      )

      // Create parent repo
      val parentRepoDir = createRepoWithTrackedFiles(
        prefix = "parent-repo",
        files = listOf("parent.txt"),
      )

      // Add child as submodule to parent
      // Note: This creates .gitmodules which is also tracked
      addSubmoduleToRepo(
        parentDir = parentRepoDir,
        childDir = childRepoDir,
        submodulePath = "submodule-b",
      )

      // Open parent with LocalRepo and initialize submodules
      val localRepo = localRepoFactory.openLocalRepo(parentRepoDir)
      localRepo.initAndUpdateSubmodulesRecursively()

      // --- Scenario 3: withSubmoduleFiles=true ---
      describe("WHEN listTrackedFiles(withSubmoduleFiles = true) is called") {
        val trackedFiles = localRepo.listTrackedFiles(withSubmoduleFiles = true)

        it("THEN returns paths from both parent and submodule (including .gitmodules)") {
          // parent.txt + .gitmodules + child.txt = 3 files
          trackedFiles shouldHaveSize 3
        }

        it("THEN includes parent.txt") {
          trackedFiles.any { it.absoluteNormalizedPathStr.endsWith("parent.txt") } shouldBe true
        }

        it("THEN includes .gitmodules") {
          trackedFiles.any { it.absoluteNormalizedPathStr.endsWith(".gitmodules") } shouldBe true
        }

        it("THEN includes submodule-b/child.txt") {
          trackedFiles.any {
            it.absoluteNormalizedPathStr.contains("submodule-b") &&
              it.absoluteNormalizedPathStr.endsWith("child.txt")
          } shouldBe true
        }
      }

      // --- Scenario 4: withSubmoduleFiles=false ---
      describe("WHEN listTrackedFiles(withSubmoduleFiles = false) is called") {
        val trackedFiles = localRepo.listTrackedFiles(withSubmoduleFiles = false)

        it("THEN returns only parent files (including .gitmodules)") {
          // parent.txt + .gitmodules = 2 files
          trackedFiles shouldHaveSize 2
        }

        it("THEN includes parent.txt") {
          trackedFiles.any { it.absoluteNormalizedPathStr.endsWith("parent.txt") } shouldBe true
        }

        it("THEN includes .gitmodules") {
          trackedFiles.any { it.absoluteNormalizedPathStr.endsWith(".gitmodules") } shouldBe true
        }

        it("THEN does NOT include any submodule files") {
          trackedFiles.none { it.absoluteNormalizedPathStr.contains("submodule-b") } shouldBe true
        }
      }
    }

    // --- Scenario 5: Multiple submodules (verifies recursion works) ---
    // Note: Nested submodules (3+ levels) are tested in LocalRepoSingleSubmoduleJVMIntegTest.
    // This test verifies that listTrackedFiles correctly aggregates files from multiple submodules.
    describe("GIVEN parent repo with multiple submodules") {
      // Create first child repo
      val child1RepoDir = createRepoWithTrackedFiles(
        prefix = "child1-repo",
        files = listOf("child1.txt"),
      )

      // Create second child repo
      val child2RepoDir = createRepoWithTrackedFiles(
        prefix = "child2-repo",
        files = listOf("child2.txt"),
      )

      // Create parent repo
      val parentRepoDir = createRepoWithTrackedFiles(
        prefix = "parent-multi-sub",
        files = listOf("parent.txt"),
      )

      // Add both children as submodules
      addSubmoduleToRepo(
        parentDir = parentRepoDir,
        childDir = child1RepoDir,
        submodulePath = "sub1",
      )
      addSubmoduleToRepo(
        parentDir = parentRepoDir,
        childDir = child2RepoDir,
        submodulePath = "sub2",
      )

      // Open parent with LocalRepo and initialize submodules
      val localRepo = localRepoFactory.openLocalRepo(parentRepoDir)
      localRepo.initAndUpdateSubmodulesRecursively()

      describe("WHEN listTrackedFiles(withSubmoduleFiles = true) is called") {
        val trackedFiles = localRepo.listTrackedFiles(withSubmoduleFiles = true)

        it("THEN returns files from parent and both submodules") {
          // parent.txt + .gitmodules + child1.txt + child2.txt = 4 files
          trackedFiles shouldHaveSize 4
        }

        it("THEN includes parent.txt") {
          trackedFiles.any { it.absoluteNormalizedPathStr.endsWith("parent.txt") } shouldBe true
        }

        it("THEN includes sub1/child1.txt") {
          trackedFiles.any {
            it.absoluteNormalizedPathStr.contains("sub1") &&
              it.absoluteNormalizedPathStr.endsWith("child1.txt")
          } shouldBe true
        }

        it("THEN includes sub2/child2.txt") {
          trackedFiles.any {
            it.absoluteNormalizedPathStr.contains("sub2") &&
              it.absoluteNormalizedPathStr.endsWith("child2.txt")
          } shouldBe true
        }
      }
    }

    // --- Scenario 6: Uninitialized submodule error ---
    describe("GIVEN repo with uninitialized submodule") {
      // Create child repo (will become submodule)
      val childRepoDir = createRepoWithTrackedFiles(
        prefix = "child-repo-uninit",
        files = listOf("child.txt"),
      )

      // Create parent repo
      val parentRepoDir = createRepoWithTrackedFiles(
        prefix = "parent-repo-uninit",
        files = listOf("parent.txt"),
      )

      // Add child as submodule
      // Note: submoduleAdd() initializes the submodule by default
      addSubmoduleToRepo(
        parentDir = parentRepoDir,
        childDir = childRepoDir,
        submodulePath = "submodule-uninit",
      )

      // Open repo WITHOUT calling initAndUpdateSubmodulesRecursively()
      // This means the LocalRepo's internal submodules list is empty,
      // but git's index expects submodules to be present
      val localRepo = localRepoFactory.openLocalRepo(parentRepoDir)

      describe("WHEN listTrackedFiles(withSubmoduleFiles = true) is called without initialization") {
        it("THEN throws exception indicating submodule paths mismatch") {
          val exception = shouldThrow<AsgardBaseException> {
            localRepo.listTrackedFiles(withSubmoduleFiles = true)
          }

          // The verify() function throws AsgardVerifyException which gets wrapped.
          // Check that the exception chain contains the expected message.
          val exceptionChainMessages = buildList {
            var current: Throwable? = exception
            while (current != null) {
              current.message?.let { add(it) }
              current = current.cause
            }
          }.joinToString(" ")

          exceptionChainMessages shouldContain "Expected submodule paths did not match actual"
        }
      }
    }
  }
})

// --- Helper Functions ---

/**
 * Creates a new git repository with the specified tracked files.
 * Each file is created with content and committed.
 */
private fun createRepoWithTrackedFiles(
  prefix: String,
  files: List<String>,
): Directory {
  val repoDir = testPathMaker().getBrandNewFolderInTmpDir(prefix, mkdirs = true)

  Git.init().setDirectory(repoDir.toJavaFile()).call().use { git ->
    files.forEach { relativePath ->
      val file = File(repoDir.toJavaFile(), relativePath)
      file.parentFile?.mkdirs()
      file.writeText("content of $relativePath")
      git.add().addFilepattern(relativePath).call()
    }
    git.commit().setMessage("Initial commit: Add files").call()
  }

  return repoDir
}

/**
 * Creates an empty git repository with no commits.
 */
private fun createEmptyRepo(prefix: String): Directory {
  val repoDir = testPathMaker().getBrandNewFolderInTmpDir(prefix, mkdirs = true)

  Git.init().setDirectory(repoDir.toJavaFile()).call().close()

  return repoDir
}

/**
 * Adds a submodule to an existing git repository.
 *
 * Note: JGit's submoduleAdd() clones and initializes the submodule in one step,
 * and also creates a .gitmodules file which is tracked.
 */
private fun addSubmoduleToRepo(
  parentDir: Directory,
  childDir: Directory,
  submodulePath: String,
) {
  Git.open(parentDir.toJavaFile()).use { git ->
    git.submoduleAdd()
      .setPath(submodulePath)
      .setURI(childDir.toJavaFile().toURI().toString())
      .call()
    git.commit().setMessage("Add submodule at $submodulePath").call()
  }
}
