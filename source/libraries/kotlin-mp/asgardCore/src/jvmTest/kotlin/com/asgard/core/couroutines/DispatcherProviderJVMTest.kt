package com.asgard.core.couroutines

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.platform.AppRuntime
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class DispatcherProviderJVMTest :
  DescribeSpec({

    describe("io() tests") {
      it("WHEN created with standard IO dispatcher is of expected type") {
        dispatcherProvider(AppRuntime.JVM_MOBILE).io() shouldBe kotlinx.coroutines.Dispatchers.IO
      }
    }

    describe("default() tests") {
      it("WHEN created with standard default dispatcher is of expected type") {
        dispatcherProvider(AppRuntime.JVM_MOBILE).default() shouldBe kotlinx.coroutines.Dispatchers.Default
      }
    }
  })
