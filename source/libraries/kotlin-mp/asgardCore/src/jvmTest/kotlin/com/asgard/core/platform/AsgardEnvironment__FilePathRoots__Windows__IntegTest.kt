package com.asgard.core.platform

import com.asgard.AsgardEnvironment
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldMatch

class AsgardEnvironment__FilePathRoots__Windows__IntegTest :
  AsgardDescribeSpec({

    describe("filePathRoots on Windows").config(
      isIntegTestEnabled(simplifiedOSSpecific = SimplifiedOS.Windows),
    ) {
      it("should return Windows temp directory (not /tmp)") {
        val tmpDir = getTmpDirRootCanonical()

        tmpDir shouldNotBe "/tmp"
        tmpDir shouldMatch Regex("^[A-Za-z]:[/\\\\].*")
      }

      it("should match java.io.tmpdir system property (canonical)") {
        val expectedTmpDir = java.io.File(System.getProperty("java.io.tmpdir")).canonicalPath
        getTmpDirRootCanonical() shouldBe expectedTmpDir
      }
    }
  })
