package com.asgard.core.util

import com.asgard.core.exception.surface.EnvironmentSetupException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.longs.shouldBeGreaterThanOrEqual
import io.kotest.matchers.longs.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.lang.System as JSystem

class SystemJVMTest :
  AsgardDescribeSpec({

    describe("getPropertyOrThrow") {
      it("should return the property value if it exists") {
        system().getPropertyOrThrow("java.version") shouldBe JSystem.getProperty("java.version")
      }

      it("should throw an exception if the property does not exist") {
        val exception =
          shouldThrow<EnvironmentSetupException> {
            system().getPropertyOrThrow("this.property.does.not.exist")
          }
        exception.message shouldContain "Property [this.property.does.not.exist] not found"
      }
    }

    describe("getPropertyOrNull") {
      it("should return null if the property does not exist") {
        system().getPropertyOrNull("this.property.does.not.exist") shouldBe null
      }

      it("should return the property value if it exists") {
        system().getPropertyOrNull("java.version") shouldBe JSystem.getProperty("java.version")
      }
    }

    describe("getEnvVariable") {
      it("should return the env variable if it exists") {
        system().getEnvVariable("PATH") shouldBe JSystem.getenv("PATH")
      }

      it("should return null if the env variable does not exist") {
        system().getEnvVariable("this.env.variable.does.not.exist") shouldBe null
      }
    }

    describe("currentTimeMillis") {
      it("should return the current time in milliseconds") {
        val before = JSystem.currentTimeMillis()
        val snapshotMillis = system().currentTimeMillis()
        val after = JSystem.currentTimeMillis()

        snapshotMillis shouldBeGreaterThanOrEqual before
        snapshotMillis shouldBeLessThanOrEqual after
      }
    }
  })
