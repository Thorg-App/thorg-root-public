package com.asgard.core.couroutines

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.coroutines.impl.DispatcherProviderJVM
import com.asgard.core.coroutines.impl.DispatcherProviderJavascript
import com.asgard.core.platform.AppRuntime
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class DispatcherProviderKtTest :
  DescribeSpec({

    describe("dispatcherProvider() tests") {
      it("should return a DispatcherProvider") {
        dispatcherProvider(AppRuntime.JVM_NON_MOBILE) shouldNotBe null
      }

      it("should return a JVM DispatcherProvider if requested") {
        dispatcherProvider(AppRuntime.JVM_NON_MOBILE)::class shouldBe DispatcherProviderJVM::class
      }

      it("should return a Javascript DispatcherProvider only if requested") {
        dispatcherProvider(AppRuntime.JAVASCRIPT)::class shouldBe DispatcherProviderJavascript::class
      }
    }
  })
