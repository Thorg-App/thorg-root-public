package com.asgard.core.threading.scope

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.out.LogLevel
import com.asgard.core.platform.AppRuntime
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.async
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TopCoroutineScopeExceptionHandlerTest :
  AsgardDescribeSpec(
    {

      describe("WHEN exception is THROWN") {
        val scope = TopCoroutineScope.default(dispatcherProvider(AppRuntime.JVM_NON_MOBILE), outFactory)

        scope
          .launch {
            throw RuntimeException("test-msg-1")
          }.join()
        val outLines = getOutLines()

        it("THEN it is LOGGED") {
          val withError = outLines.filter { it.logLevel == LogLevel.ERROR }

          withError.size shouldBe 1
          withError.any { it.toString().contains("test-msg-1") } shouldBe true
        }

        it("THEN scope is still alive") {
          scope.isActive shouldBe true
          scope.async { 42 }.await() shouldBe 42
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        autoClearOutLinesAfterTest = true,
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DONT_VERIFY,
      ),
  )
