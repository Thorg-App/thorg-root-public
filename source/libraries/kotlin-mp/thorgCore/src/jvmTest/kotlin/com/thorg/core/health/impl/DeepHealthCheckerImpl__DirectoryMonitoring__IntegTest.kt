package com.thorg.core.health.impl

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class DeepHealthCheckerImpl__DirectoryMonitoring__IntegTest :
  ThorgKernelDescribeSpec({

    describe("checkDirectoryMonitoring via ThorgKernel").config(
      enabledIf = { isIntegTestEnabled() },
    ) {

      it("WHEN health check is run via kernel THEN it should succeed") {
        // GIVEN - Kernel is initialized (provided by ThorgKernelDescribeSpec)

        // WHEN
        val result = kernel.deepHealthChecker.checkDirectoryMonitoring()

        // THEN
        result.success.shouldBeTrue()
        result.errorMessage.shouldBeNull()
        result.eventType shouldBe "FileCreated"
        result.durationMs shouldBeGreaterThan 0L
        result.durationMs shouldBeLessThan 2000L // Should succeed before timeout
      }

      it("WHEN health check is run multiple times THEN all should succeed") {
        // GIVEN - Kernel is initialized

        // WHEN - Run health check 5 times
        val results =
          (1..5).map {
            kernel.deepHealthChecker.checkDirectoryMonitoring()
          }

        // THEN - All should succeed
        results.forEach { result ->
          result.success.shouldBeTrue()
          result.errorMessage.shouldBeNull()
          result.eventType shouldBe "FileCreated"
        }
      }

      it("WHEN health check runs THEN kernel file watcher should not be affected") {
        // GIVEN - Kernel is initialized and watching vaults
        val initialVaults = kernel.vaults()

        // WHEN - Run health check
        val result = kernel.deepHealthChecker.checkDirectoryMonitoring()

        // THEN
        result.success.shouldBeTrue()

        // AND kernel still functions normally
        val finalVaults = kernel.vaults()
        finalVaults shouldBe initialVaults

        // Health check creates its own isolated file watcher, so kernel's watcher is unaffected
      }
    }
  })
