package com.asgard.core.file

import com.asgard.AsgardEnvironment
import com.asgard.core.file.impl.filePath
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class DirectoryFactoryUnixyIntegTest :
  AsgardDescribeSpec({

    describe("DirectoryFactoryTest").config(
      isIntegTestEnabled(
        SimplifiedOS.Unixy,
      ),
    ) {
      val tmpDir = getTmpDirRootCanonical()

      describe("directory factory") {
        it("WHEN creating a directory from path string THEN should create a file with the correct path") {
          val path = "$tmpDir/test_file.txt"
          val dir = directory(path)
          dir.absoluteNormalizedPathStr shouldBe path
        }

        it("WHEN creating a directory from FilePath THEN should create a file with the correct path") {
          val path = "$tmpDir/test_file.txt"
          val dir = directory(filePath(path))
          dir.absoluteNormalizedPathStr shouldBe path
        }
      }
    }
  })
