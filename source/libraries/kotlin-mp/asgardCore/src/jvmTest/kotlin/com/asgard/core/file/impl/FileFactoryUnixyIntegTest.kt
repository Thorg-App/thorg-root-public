package com.asgard.core.file.impl

import com.asgard.AsgardEnvironment
import com.asgard.core.file.file
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class FileFactoryUnixyIntegTest :
  AsgardDescribeSpec({

    describe("FileFactoryUnixyIntegTest").config(
      isIntegTestEnabled(
        SimplifiedOS.Unixy,
      ),
    ) {
      val tmpDir = getTmpDirRootCanonical()

      describe("file factory") {
        it("WHEN creating a file from path string THEN should create a file with the correct path") {
          val path = "$tmpDir/test_file.txt"
          val file = file(path)
          file.absoluteNormalizedPathStr shouldBe path
        }

        it("WHEN creating a file from FilePath THEN should create a file with the correct path") {
          val path = "$tmpDir/test_file.txt"
          val file = file(FilePathImpl(path))
          file.absoluteNormalizedPathStr shouldBe path
        }
      }
    }
  })
