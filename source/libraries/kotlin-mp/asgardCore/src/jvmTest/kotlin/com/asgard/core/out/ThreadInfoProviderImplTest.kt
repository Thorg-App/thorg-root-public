package com.asgard.core.out

import com.asgard.core.util.FakeSystem
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class ThreadInfoProviderImplTest :
  AsgardDescribeSpec({

    describe("getThreadInfo") {
      it("when kotlinx.coroutines.debug is not set then give null") {
        val threadInfoProvider = ThreadInfoProviderImpl(FakeSystem(propertyMap = emptyMap()))

        threadInfoProvider.getThreadInfo() shouldBe null
      }

      it("when kotlinx.coroutines.debug is set then give thread info") {
        val threadInfoProvider =
          ThreadInfoProviderImpl(
            FakeSystem(propertyMap = mapOf("kotlinx.coroutines.debug" to "on")),
          )

        val threadInfo = threadInfoProvider.getThreadInfo()
        threadInfo.shouldNotBeNull()
      }
    }
  })
