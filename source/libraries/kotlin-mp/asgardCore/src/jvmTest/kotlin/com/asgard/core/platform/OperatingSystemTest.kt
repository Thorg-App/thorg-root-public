package com.asgard.core.platform

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class OperatingSystemTest :
  AsgardDescribeSpec({
    describe("getOperatingSystem") {
      it("should return a valid operating system") {
        val os = getOperatingSystem(AppRuntime.JVM_NON_MOBILE)
        os shouldNotBe OperatingSystem.UNKNOWN
      }

      it("should return consistent results on multiple calls") {
        val os1 = getOperatingSystem(AppRuntime.JVM_NON_MOBILE)
        val os2 = getOperatingSystem(AppRuntime.JVM_NON_MOBILE)
        os1 shouldBe os2
      }

      it("should return android when jvm mobile is used") {
        val os = getOperatingSystem(AppRuntime.JVM_MOBILE)

        os shouldBe OperatingSystem.ANDROID
      }

      it("should return one of the expected operating systems on JVM") {
        val os = getOperatingSystem(AppRuntime.JVM_NON_MOBILE)
        val expectedPossibleValues =
          setOf(
            OperatingSystem.WINDOWS,
            OperatingSystem.MAC,
            OperatingSystem.LINUX,
          )
        (os in expectedPossibleValues || os == OperatingSystem.UNKNOWN) shouldBe true
      }
    }
  })
