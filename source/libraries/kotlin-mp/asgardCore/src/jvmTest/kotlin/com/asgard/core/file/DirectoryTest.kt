package com.asgard.core.file

import com.asgard.core.platform.SimplifiedOS
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty

@OptIn(ExperimentalKotest::class)
class DirectoryTest :
  AsgardDescribeSpec({

    describe("Companion Object") {

      describe("home()").config(isIntegTestEnabled(simplifiedOSSpecific = SimplifiedOS.Unixy)) {

        it("THEN returns a directory that exists") {
          val homeDir = Directory.home()

          homeDir.exists() shouldBe true
        }

        it("THEN returns a non-empty path") {
          val homeDir = Directory.home()

          homeDir.absoluteNormalizedPathStr.shouldNotBeEmpty()
        }

        it("THEN it should be home directory using System.getProperty(\"user.home\")") {
          val homeDir = Directory.home()

          homeDir.absoluteNormalizedPathStr shouldBe System.getProperty("user.home")
        }
      }

      describe("workingDir()").config(isIntegTestEnabled()) {

        it("THEN returns a directory that exists") {
          val workingDir = Directory.workingDir()

          workingDir.exists() shouldBe true
        }

        it("THEN returns a non-empty path") {
          val workingDir = Directory.workingDir()

          workingDir.absoluteNormalizedPathStr.shouldNotBeEmpty()
        }

        it("THEN it should be working directory using System.getProperty(\"user.dir\")") {
          val workingDir = Directory.workingDir()

          workingDir.absoluteNormalizedPathStr shouldBe System.getProperty("user.dir")
        }
      }
    }
  })
