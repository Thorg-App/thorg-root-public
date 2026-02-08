package com.thorg.serialization

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.serialization.JsonUtil
import io.kotest.matchers.shouldBe
import kotlinx.serialization.Serializable

@Serializable
data class TestClass(
  val a: String?,
  val b: String,
)

class JsonUtilTest :
  AsgardDescribeSpec({

    describe("JsonUtil") {
      it("WHEN has nulls THEN do not serialize them") {
        val testClass = TestClass(null, "b")

        JsonUtil.toJson(TestClass.serializer(), testClass) shouldBe """{"b":"b"}"""
      }
    }
  })
