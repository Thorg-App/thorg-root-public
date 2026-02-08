package com.thorg.devCli.shellWrapped.postbuild.packager.impl.data

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.devCli.shellWrapped.postBuild.packager.vsc.impl.data.PackageInfo
import com.thorg.devCli.shellWrapped.postBuild.packager.vsc.impl.data.ParsedVersion
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.data.forAll
import io.kotest.data.row
import io.kotest.matchers.shouldBe

class PackageInfoTest :
  AsgardDescribeSpec({
    val simpleName = PackageInfoTest::class.simpleName.toString()

    describe(simpleName) {
      describe("getParsedVersion") {
        it("parses standard semver versions correctly") {
          // Arrange
          val packageInfo = PackageInfo(version = "1.2.3")

          // Act
          val parsedVersion = packageInfo.getParsedVersion()

          // Assert
          parsedVersion shouldBe
            ParsedVersion(
              major = 1,
              minor = 2,
              patch = 3,
              buildMetadata = null,
            )
        }

        it("parses versions with build metadata correctly") {
          // Arrange
          val packageInfo = PackageInfo(version = "2.5.1-beta.1")

          // Act
          val parsedVersion = packageInfo.getParsedVersion()

          // Assert
          parsedVersion shouldBe
            ParsedVersion(
              major = 2,
              minor = 5,
              patch = 1,
              buildMetadata = "beta.1",
            )
        }

        it("throws exception for version with fewer than 3 components") {
          // Arrange
          val packageInfo = PackageInfo(version = "1.2")

          // Act & Assert
          shouldThrow<IllegalArgumentException> {
            packageInfo.getParsedVersion()
          }.message shouldBe "Version string must have at least major.minor.patch components"
        }

        describe("handles invalid version components") {
          it("throws exception for invalid major version") {
            // Arrange
            val packageInfo = PackageInfo(version = "x.2.3")

            // Act & Assert
            shouldThrow<IllegalArgumentException> {
              packageInfo.getParsedVersion()
            }.message shouldBe "Invalid major version: x"
          }

          it("throws exception for invalid minor version") {
            // Arrange
            val packageInfo = PackageInfo(version = "1.x.3")

            // Act & Assert
            shouldThrow<IllegalArgumentException> {
              packageInfo.getParsedVersion()
            }.message shouldBe "Invalid minor version: x"
          }

          it("throws exception for invalid patch version") {
            // Arrange
            val packageInfo = PackageInfo(version = "1.2.x")

            // Act & Assert
            shouldThrow<IllegalArgumentException> {
              packageInfo.getParsedVersion()
            }.message shouldBe "Invalid patch version: x"
          }
        }

        describe("parametrized tests") {
          context("valid version formats") {
            forAll(
              row("1.0.0", ParsedVersion(1, 0, 0, null)),
              row("0.1.0", ParsedVersion(0, 1, 0, null)),
              row("0.0.1", ParsedVersion(0, 0, 1, null)),
              row("10.20.30", ParsedVersion(10, 20, 30, null)),
              row("1.0.0-alpha", ParsedVersion(1, 0, 0, "alpha")),
              row("1.0.0-alpha.1", ParsedVersion(1, 0, 0, "alpha.1")),
              row("1.0.0-rc.1", ParsedVersion(1, 0, 0, "rc.1")),
              row("2.1.3-dev.build456", ParsedVersion(2, 1, 3, "dev.build456")),
              row("3.0.0-SNAPSHOT", ParsedVersion(3, 0, 0, "SNAPSHOT")),
            ) { versionString, expected ->
              val packageInfo = PackageInfo(version = versionString)
              packageInfo.getParsedVersion() shouldBe expected
            }
          }
        }
      }
    }
  })
