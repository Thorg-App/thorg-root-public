package com.asgard.core.serialization

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

@Serializable
data class TestClass(
  val a: String?,
  val b: String,
)

class kotlinxJsonSerializerTest :
  DescribeSpec({

    describe("kotlinxJsonSerializer") {
      it("WHEN has nulls THEN do not serialize them") {
        val testClass = TestClass(null, "b")

        kotlinxJsonSerializer.encodeToString(testClass) shouldBe """{"b":"b"}"""
      }
    }
  })
