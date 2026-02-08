package com.asgard.core.file

import com.asgard.AsgardEnvironment
import com.asgard.core.file.impl.FilePathFactory
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@OptIn(ExperimentalKotest::class)
class DirectoryUnixyIntegTest :
  AsgardDescribeSpec({

    describe("DirectoryUnixyIntegTest").config(
      isIntegTestEnabled(
        SimplifiedOS.Unixy,
      ),
    ) {
      val tmpDir = getTmpDirRootCanonical()

      describe("directory() with filePath") {
        it("should return a Directory") {
          val dir = directory(FilePathFactory.createPath(tmpDir, "hi"))

          dir shouldNotBe null

          dir.absoluteNormalizedPathStr shouldBe "$tmpDir/hi"
        }
      }

      describe("directory() produced object should be Set friendly") {
        it("SHOULD contain equals and hashcode") {
          val dir1 = directory(FilePathFactory.createPath(tmpDir, "hi"))
          val dir2 = directory(FilePathFactory.createPath(tmpDir, "hi"))

          dir1 shouldBe dir2
          dir1.hashCode() shouldBe dir2.hashCode()
        }

        it("SHOULD get de-duped when used with SET") {
          val dir1 = directory(FilePathFactory.createPath(tmpDir, "hi"))
          val dir2 = directory(FilePathFactory.createPath(tmpDir, "hi"))

          val set = setOf(dir1, dir2)

          set.size shouldBe 1
        }
      }
    }
  })
