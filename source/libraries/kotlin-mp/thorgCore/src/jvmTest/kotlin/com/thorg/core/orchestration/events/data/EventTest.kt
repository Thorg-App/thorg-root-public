package com.thorg.core.orchestration.events.data

import com.asgard.testTools.SealedClassAsserter
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.serialization.JsonUtil
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

class EventTest :
  AsgardDescribeSpec({

    describe("hierarchy tests") {
      it("Validate that all children of Event have @Serializable annotation") {
        SealedClassAsserter.assertAllChildClassesAreSerializable(Event::class)
      }
    }

    describe("testing serialization") {
      describe("GIVEN a UnitTestEvent WHEN serialized to JSON") {
        val originalEvent = UnitTestEvent("child-property-value")
        val actualJson = originalEvent.toJson()

        val actualJsonElement = JsonUtil.toJsonElement(actualJson)

        it("Contains value from parent") {
          actualJsonElement.jsonObject["eventType"] shouldBe JsonPrimitive("EventForUnitTest")
        }

        it("Contains value from child class's constructor property") {
          actualJsonElement.jsonObject["childConstructorProperty"] shouldBe JsonPrimitive("child-property-value")
        }
      }
    }

    describe("eventSequenceNum tests") {
      it("creation id should be sequentially incremented") {
        val event1 = UnitTestEvent()
        val event2 = UnitTestEvent()
        val event3 = UnitTestEvent()

        event2.eventSequenceNum.value shouldBe event1.eventSequenceNum.value + 1
        event3.eventSequenceNum.value shouldBe event1.eventSequenceNum.value + 2
      }

      it("Serializes as simple Long primitive (not as object wrapper)") {
        val event = UnitTestEvent()
        val actualJson = event.toJson()
        val actualJsonElement = JsonUtil.toJsonElement(actualJson)

        actualJsonElement.jsonObject["eventSequenceNum"] shouldBe JsonPrimitive(event.eventSequenceNum.value)
      }

      it("EventSequenceNum comparison works correctly") {
        val lower = EventSequenceNum(5)
        val higher = EventSequenceNum(10)

        (higher > lower) shouldBe true
        (lower < higher) shouldBe true
        (lower == EventSequenceNum(5)) shouldBe true
      }
    }
  })
