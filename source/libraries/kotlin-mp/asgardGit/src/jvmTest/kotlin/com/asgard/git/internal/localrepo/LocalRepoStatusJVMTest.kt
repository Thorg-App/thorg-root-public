package com.asgard.git.internal.localrepo

import com.asgard.git.LocalRepo
import com.asgard.testTools.TestPathMakerV2
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class LocalRepoStatusJVMTest :
  DescribeSpec({

    describe("GIVEN test data repo") {
      val repo = creatNewRepo()

      it("WHEN repo hasn't been messed with THEN status should be clean") {
        repo.status().isClean shouldBe true
      }

      val newFile = repo.asDirectory().resolve("subFolder/newFile.txt")
      newFile.createParentDirectories()
      newFile.appendText("line1")
      newFile.appendText("line2")

      it("THEN it should show up as non tracked changes") {
        val status = repo.status()

        status.isClean shouldBe false
        status.untrackedFiles.size shouldBe 1

        status.untrackedFiles
          .iterator()
          .next()
          .relativePath shouldBe "subFolder/newFile.txt"
        status.uncommittedFiles.size shouldBe 0
      }

      it("AND WHEN I move files to staging THEN status responds") {
        repo.addAllToStaging()

        val status = repo.status()
        status.isClean shouldBe false
        status.untrackedFiles.size shouldBe 0
        status.uncommittedFiles.size shouldBe 1
        val uncommittedChanges = status.uncommittedFiles
        uncommittedChanges.iterator().next().relativePath shouldBe "subFolder/newFile.txt"
      }

      it("AND WHEN I delete it and add all to staging, THEN status should be clean again") {
        newFile.delete()

        repo.addAllToStaging()

        val status = repo.status()
        status.isClean shouldBe true
        status.untrackedFiles.size shouldBe 0
        status.uncommittedFiles.size shouldBe 0
      }
    }
  })

private suspend fun creatNewRepo(): LocalRepo {
  val brandNewFolderInTmpDir = TestPathMakerV2().getBrandNewFolderInTmpDir()

  brandNewFolderInTmpDir.mkdirs()

  val repo = localRepoTestFactory().initializeRepo(brandNewFolderInTmpDir)

  brandNewFolderInTmpDir
    .resolve("file1.txt")
    .writeText("line1")
  repo.addAllToStaging()
  repo.commitChanges("first commit")
  return repo
}
