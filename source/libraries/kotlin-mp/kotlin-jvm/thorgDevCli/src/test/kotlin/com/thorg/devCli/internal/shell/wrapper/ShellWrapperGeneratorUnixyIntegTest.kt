package com.thorg.devCli.internal.shell.wrapper

import com.asgard.core.platform.SimplifiedOS
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import java.nio.file.Paths

@OptIn(ExperimentalKotest::class)
class ShellWrapperGeneratorUnixyIntegTest :
  AsgardDescribeSpec({

    describe("ShellWrapperGeneratorUnixyIntegTest").config(
      isIntegTestEnabled(
        SimplifiedOS.Unixy,
      ),
    ) {
      val generator = ShellWrapperGenerator()

      describe("GIVEN a ShellWrapperGenerator") {
        describe("WHEN generating function names") {
          it("THEN should handle simple file names") {
            // GIVEN
            val path = Paths.get("HiThorgMain.kt")

            // WHEN
            val result = generator.generateFunctionName(path)

            // THEN
            result shouldBe "thorg_dev.hi_thorg.kt"
          }

          it("THEN should handle nested directories") {
            // GIVEN
            val path = Paths.get("dogAndPony/circus/HiShowMain.kt")

            // WHEN
            val result = generator.generateFunctionName(path)

            // THEN
            result shouldBe "thorg_dev.dog_and_pony.circus.hi_show.kt"
          }
        }

        describe("WHEN generating Kotlin class names") {
          it("THEN should handle simple file names") {
            // GIVEN
            val path = Paths.get("HiThorgMain.kt")

            // WHEN
            val result = generator.generateKotlinClassName(path)

            // THEN
            result shouldBe "com.thorg.devCli.shellWrapped.HiThorgMainKt"
          }

          it("THEN should handle nested directories") {
            // GIVEN
            val path = Paths.get("dogAndPony/circus/HiShowMain.kt")

            // WHEN
            val result = generator.generateKotlinClassName(path)

            // THEN
            result shouldBe "com.thorg.devCli.shellWrapped.dogAndPony.circus.HiShowMainKt"
          }
        }

        describe("WHEN formatting wrapper functions") {
          it("THEN should generate correct bash function") {
            // GIVEN
            val functionName = "thorg_dev.hi_thorg.kt"
            val kotlinClass = "com.thorg.devCli.shellWrapped.HiThorgMainKt"

            // WHEN
            val result = generator.formatWrapperFunction(functionName, kotlinClass)

            // THEN
            val expected =
              """
          |
          |# Auto-Generated. 
          |thorg_dev.hi_thorg.kt() {
          |  _thorg_dev.kotlin_wrapper_run com.thorg.devCli.shellWrapped.HiThorgMainKt "$@"
          |}
          |export -f thorg_dev.hi_thorg.kt
          |
              """.trimMargin()
            result shouldBe expected
          }
        }
      }
    }
  })
