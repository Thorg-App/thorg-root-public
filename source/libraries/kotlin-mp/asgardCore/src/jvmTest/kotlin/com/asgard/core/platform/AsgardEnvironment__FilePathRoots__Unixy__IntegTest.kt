package com.asgard.core.platform

import com.asgard.AsgardEnvironment
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.matchers.shouldBe
import java.io.File

class AsgardEnvironment__FilePathRoots__Unixy__IntegTest :
  AsgardDescribeSpec({

    describe("filePathRoots on Unixy systems").config(
      isIntegTestEnabled(simplifiedOSSpecific = SimplifiedOS.Unixy),
    ) {
      it("should match java.io.tmpdir system property (normalized)") {
        val expectedTmpDir = File(System.getProperty("java.io.tmpdir")?.trimEnd('\\', '/')).canonicalPath

        getTmpDirRootCanonical() shouldBe expectedTmpDir
      }
    }
  })
