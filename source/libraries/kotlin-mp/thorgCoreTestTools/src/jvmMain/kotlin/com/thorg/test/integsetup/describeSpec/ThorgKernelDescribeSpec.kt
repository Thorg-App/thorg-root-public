package com.thorg.test.integsetup.describeSpec

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.dev_only.GlobalKernel
import com.thorg.test.integsetup.kernelForTest.ThorgKernelForTestsFactory
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import io.kotest.core.spec.Spec
import kotlinx.coroutines.delay

val thorgKernelForTestsFactory = ThorgKernelForTestsFactory.standard()

/**
 * [ThorgKernelDescribeSpec](thorg://notes/w376855p6ykism67pdj34cm)
 *
 * This is a describe spec that will contain helpful boilerplate when testing
 * [[ThorgKernel]].
 *
 * Refer to [[ThorgKernelDescribeSpecInActionTest]] for example usage.
 *
 * It will provide a default thorg kernel in a new directory (can be overridden with custom
 * factory thorg kernel method). And will make sure the thorg kernel is closed after the spec
 * has completed. */
@AnchorPoint("anchor_point.m2oPZq0yPiXqcoK0zFZ8yJR1")
abstract class ThorgKernelDescribeSpec(
  body: ThorgKernelDescribeSpec.() -> Unit = {},
  private val config: ThorgKernelDescribeSpecConfig = ThorgKernelDescribeSpecConfig(),
) : AsgardDescribeSpec(
  config = config.asgardDescribeSpecConfig,
) {
  private val out = outFactory.getOutForClass(ThorgKernelDescribeSpec::class)

  /**
   * `lateinit` so we can assign it inside `beforeSpec`.
   * We will create the kernel once the spec actually starts.
   */
  private lateinit var kernelImpl: ThorgKernelForTests

  /** Public accessor to the kernel once it's created. */
  val kernel: ThorgKernelForTests get() = kernelImpl

  override suspend fun beforeSpec(spec: Spec) {
    // First let the superclass perform it's configuration
    super.beforeSpec(spec)

    // Now that parent's beforeSpec is done, create the kernel
    kernelImpl = config.kernelFactoryMethod(config.thorgTestContext)

    GlobalKernel.kernel = kernelImpl

    alignmentChecks()
  }

  private fun alignmentChecks() {
    require(
      config.thorgTestContext.testOutManager == config.asgardDescribeSpecConfig.testOutManager
    ) {
      "ThorgTestContext.testOutManager must match AsgardDescribeSpecConfig.testOutManager. Otherwise there could " +
        "be a mismatch of what out manager is used in objects that are wired up from test context and the " +
        "assertions on out manager that are done as part of asgard spec."
    }

    require(
      config.thorgTestContext.outFactory == config.asgardDescribeSpecConfig.testOutManager.outFactory
    ) {
      "ThorgTestContext.outFactory must match AsgardDescribeSpecConfig.outFactory. Otherwise there could " +
        "be a mismatch of what out factory is used in objects that are wired up from test context and the " +
        "assertions on out factory that are done as part of asgard spec."
    }
  }

  init {
    body()
  }

  suspend fun reInitializeKernel() {
    out.infoHighlight("Re-initializing kernel")

    if (::kernelImpl.isInitialized) {
      kernelImpl.close()
    }

    kernelImpl = config.kernelFactoryMethod(config.thorgTestContext.copyWithNewScope())
  }

  override suspend fun afterSpec(spec: Spec) {
    GlobalKernel.kernel = null

    // If the spec did not perform the initialization of thorg kernel
    // then there is nothing to close.
    if (::kernelImpl.isInitialized) {
      kernelImpl.close()

      if (config.delayAfterThorgKernelClose != null) {
        delay(config.delayAfterThorgKernelClose)
      }
    }

    super.afterSpec(spec)
  }

  suspend fun awaitKernelSettled() {
    kernelImpl.awaitZeroOutstandingEventsWithoutDelay()
  }
}
