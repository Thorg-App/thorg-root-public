package com.asgard.core.data

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.comparables.shouldBeLessThanOrEqualTo
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith

// Test exception classes defined outside of test scopes
class TestExceptionWithOmittedStackTrace(
  message: String,
) : AsgardBaseException(message) {
  override val shouldOmitStackTraceFromLogging: Boolean = true
}

class AnotherTestExceptionWithOmittedStackTrace(
  message: String,
) : AsgardBaseException(message) {
  override val shouldOmitStackTraceFromLogging: Boolean = true
}

class SerializableThrowableTest :
  DescribeSpec({

    describe("fromThrowable with regular Throwable") {
      val throwable = RuntimeException("Test error message")
      val serializableThrowable = SerializableThrowable.fromThrowable(throwable)

      it("THEN className is set correctly") {
        serializableThrowable.className shouldBe "java.lang.RuntimeException"
      }

      it("THEN message is set correctly") {
        serializableThrowable.message shouldBe "Test error message"
      }

      it("THEN stackTrace is included") {
        serializableThrowable.stackTrace shouldNotBe "[omitted]"
        serializableThrowable.stackTrace shouldNotBe ""
        // Stack trace should contain only frames (starts with \tat)
        serializableThrowable.stackTrace
          .lines()
          .filter { it.isNotBlank() }
          .forEach { line ->
            line shouldStartWith "\tat "
          }
      }

      it("THEN values list is empty for regular exceptions") {
        serializableThrowable.values shouldBe listOf()
      }
    }

    describe("fromThrowable with AsgardBaseException (shouldOmitStackTraceFromLogging = false)") {
      val exception = AsgardBaseException("Test exception", Val("testValue", ValType.STRING_USER_AGNOSTIC))
      val serializableThrowable = SerializableThrowable.fromThrowable(exception)

      it("THEN className is set correctly") {
        serializableThrowable.className shouldBe "com.asgard.core.exception.base.AsgardBaseException"
      }

      it("THEN message is set correctly") {
        serializableThrowable.message shouldContain "Test exception"
      }

      it("THEN stackTrace is included (not omitted by default)") {
        serializableThrowable.stackTrace shouldNotBe "[omitted]"
        serializableThrowable.stackTrace shouldNotBe ""
        // Stack trace should contain only frames (starts with \tat)
        serializableThrowable.stackTrace
          .lines()
          .filter { it.isNotBlank() }
          .forEach { line ->
            line shouldStartWith "\tat "
          }
      }

      it("THEN values list contains SerializableVal objects") {
        serializableThrowable.values.size shouldBe 1
        val serializableVal = serializableThrowable.values[0]
        serializableVal.type shouldBe ValType.STRING_USER_AGNOSTIC
        serializableVal.value.toString() shouldContain "testValue"
      }
    }

    describe("fromThrowable with AsgardBaseException with multiple Val objects") {
      val exception =
        AsgardBaseException(
          "Multiple values test",
          Val("value1", ValType.STRING_USER_AGNOSTIC),
          Val("value2", ValType.STRING_USER_AGNOSTIC),
          Val(42, ValType.COUNT),
        )
      val serializableThrowable = SerializableThrowable.fromThrowable(exception)

      it("THEN values list contains all SerializableVal objects") {
        serializableThrowable.values.size shouldBe 3
        serializableThrowable.values[0].type shouldBe ValType.STRING_USER_AGNOSTIC
        serializableThrowable.values[0].value.toString() shouldContain "value1"
        serializableThrowable.values[1].type shouldBe ValType.STRING_USER_AGNOSTIC
        serializableThrowable.values[1].value.toString() shouldContain "value2"
        serializableThrowable.values[2].type shouldBe ValType.COUNT
        serializableThrowable.values[2].value.toString() shouldContain "42"
      }
    }

    describe("fromThrowable with AsgardBaseException subclass (shouldOmitStackTraceFromLogging = true)") {
      val exception = TestExceptionWithOmittedStackTrace("Test exception with omitted stack trace")
      val serializableThrowable = SerializableThrowable.fromThrowable(exception)

      it("THEN className is set correctly") {
        serializableThrowable.className shouldContain "TestExceptionWithOmittedStackTrace"
      }

      it("THEN message is set correctly") {
        serializableThrowable.message shouldContain "Test exception with omitted stack trace"
      }

      it("THEN stackTrace is omitted") {
        serializableThrowable.stackTrace shouldBe "[omitted]"
      }
    }

    describe("toSerializableThrowable extension function") {
      val throwable = IllegalArgumentException("Invalid argument")
      val serializableThrowable = throwable.toSerializableThrowable()

      it("THEN converts throwable correctly") {
        serializableThrowable.className shouldBe "java.lang.IllegalArgumentException"
        serializableThrowable.message shouldBe "Invalid argument"
        serializableThrowable.stackTrace shouldNotBe "[omitted]"
      }
    }

    describe("toSerializableThrowable with exception that omits stack trace") {
      val exception = AnotherTestExceptionWithOmittedStackTrace("Another test")
      val serializableThrowable = exception.toSerializableThrowable()

      it("THEN stackTrace is omitted") {
        serializableThrowable.stackTrace shouldBe "[omitted]"
      }
    }

    describe("fromThrowable with throwable with null message") {
      val throwable = RuntimeException(null as String?)
      val serializableThrowable = SerializableThrowable.fromThrowable(throwable)

      it("THEN message is empty string") {
        serializableThrowable.message shouldBe ""
      }
    }

    describe("serialization round-trip") {
      val original =
        SerializableThrowable(
          className = "com.example.TestException",
          stackTrace = "[omitted]",
          message = "Test message",
          values = listOf(),
        )

      it("THEN can serialize to JSON and deserialize back") {
        val json = original.toJson()
        json shouldContain "\"class\":\"com.example.TestException\""
        json shouldContain "\"stackTrace\":\"[omitted]\""
        json shouldContain "\"message\":\"Test message\""
        json shouldContain "\"values\":[]"
      }
    }

    describe("serialization round-trip with values") {
      val exception =
        AsgardBaseException(
          "Test message",
          Val("test", ValType.STRING_USER_AGNOSTIC),
        )
      val serializableThrowable = SerializableThrowable.fromThrowable(exception)

      it("THEN can serialize to JSON with proper structure (not double-encoded)") {
        val json = serializableThrowable.toJson()
        json shouldContain "\"class\":\"com.asgard.core.exception.base.AsgardBaseException\""
        json shouldContain "Test message" // Just check that the message is in there somewhere
        json shouldContain "\"values\":"

        // The key test: values should be JSON objects, not escaped strings
        // Should see: "values":[{"value":"test","type":"STRING_USER_AGNOSTIC"}]
        // NOT: "values":["{\"value\":\"test\",\"type\":\"STRING_USER_AGNOSTIC\"}"]
        json shouldContain "\"values\":[{\"value\""
        json shouldNotContain "\"values\":[\"{\\\"" // Should NOT have escaped quotes
      }
    }

    describe("nested exception values serialization") {
      val innerException =
        AsgardBaseException(
          "Inner exception",
          Val("innerValue", ValType.STRING_USER_AGNOSTIC),
        )
      val outerException =
        AsgardBaseException(
          "Outer exception",
          Val(innerException),
          Val("outerValue", ValType.STRING_USER_AGNOSTIC),
        )
      val serializableThrowable = SerializableThrowable.fromThrowable(outerException)

      it("THEN serializes nested exception values without double-encoding") {
        val json = serializableThrowable.toJson()

        // Should have two values in the outer exception
        serializableThrowable.values.size shouldBe 2

        // The throwable value should be a proper JSON object
        serializableThrowable.values[0].type shouldBe ValType.THROWABLE_KT

        // The entire JSON should contain values as JSON objects
        json shouldContain "\"values\":"
        json shouldContain "\"type\":\"THROWABLE_KT\""

        // Verify no double-encoding in the values array: should NOT start with escaped quote
        // The values array should be: "values":[{...},{...}]
        // NOT: "values":["{...}","{...}"]
        json shouldContain "\"values\":[{"
        json shouldNotContain "\"values\":[\"{"
      }
    }

    describe("fromThrowable with exception having cause") {
      val causeException = IllegalStateException("root cause")
      val outerException = RuntimeException("outer error", causeException)
      val serializableThrowable = SerializableThrowable.fromThrowable(outerException)

      it("THEN outer exception is captured correctly") {
        serializableThrowable.className shouldBe "java.lang.RuntimeException"
        serializableThrowable.message shouldBe "outer error"
      }

      it("THEN cause is captured as nested object") {
        serializableThrowable.cause shouldNotBe null
        serializableThrowable.cause!!.className shouldBe "java.lang.IllegalStateException"
        serializableThrowable.cause!!.message shouldBe "root cause"
        serializableThrowable.cause!!.cause shouldBe null
      }

      it("THEN outer stackTrace does NOT contain 'Caused by'") {
        serializableThrowable.stackTrace shouldNotContain "Caused by"
      }

      it("THEN stackTrace contains ONLY frames (no class/message)") {
        serializableThrowable.stackTrace shouldNotContain "RuntimeException"
        serializableThrowable.stackTrace shouldNotContain "outer error"
        // Every non-empty line should start with "\tat "
        serializableThrowable.stackTrace
          .lines()
          .filter { it.isNotBlank() }
          .forEach { line ->
            line shouldStartWith "\tat "
          }
      }
    }

    describe("fromThrowable with cycle detection") {
      it("THEN handles circular cause reference without stack overflow") {
        // Create circular reference (rare but possible)
        val exception1 = RuntimeException("first")
        val exception2 = RuntimeException("second", exception1)

        try {
          // Use reflection to create cycle (unusual but possible in exotic code)
          val causeField = Throwable::class.java.getDeclaredField("cause")
          causeField.isAccessible = true
          causeField.set(exception1, exception2)

          // Should not throw StackOverflowError
          val result = SerializableThrowable.fromThrowable(exception1)
          result.className shouldBe "java.lang.RuntimeException"
          // Cause chain should be truncated at some point
        } catch (e: java.lang.reflect.InaccessibleObjectException) {
          // Java 9+ module restrictions prevent reflection on java.lang.Throwable
          // Skip this test - the depth limit test below still validates cycle protection
        }
      }

      it("THEN enforces MAX_CAUSE_DEPTH limit") {
        // Create deep cause chain
        var current: Throwable = RuntimeException("root")
        repeat(30) { i ->
          current = RuntimeException("level-$i", current)
        }

        val result = SerializableThrowable.fromThrowable(current)

        // Count depth
        var depth = 0
        var node: SerializableThrowable? = result
        while (node != null) {
          depth++
          node = node.cause
        }

        depth shouldBeLessThanOrEqualTo 21 // MAX_CAUSE_DEPTH + 1 for the root
      }
    }

    describe("fromThrowable with multiple nested causes") {
      val rootCause = IllegalArgumentException("root")
      val middleCause = IllegalStateException("middle", rootCause)
      val outerException = RuntimeException("outer", middleCause)
      val serializableThrowable = SerializableThrowable.fromThrowable(outerException)

      it("THEN entire cause chain is captured") {
        serializableThrowable.className shouldBe "java.lang.RuntimeException"
        serializableThrowable.cause shouldNotBe null
        serializableThrowable.cause!!.className shouldBe "java.lang.IllegalStateException"
        serializableThrowable.cause!!.cause shouldNotBe null
        serializableThrowable.cause!!.cause!!.className shouldBe "java.lang.IllegalArgumentException"
        serializableThrowable.cause!!.cause!!.cause shouldBe null
      }
    }

    describe("fromThrowable with AsgardBaseException having cause") {
      val causeException = RuntimeException("cause")
      val asgardException = AsgardBaseException("asgard error", causeException, Val("testVal", ValType.STRING_USER_AGNOSTIC))
      val serializableThrowable = SerializableThrowable.fromThrowable(asgardException)

      it("THEN values are captured in outer exception") {
        serializableThrowable.values.size shouldBe 1
        serializableThrowable.values[0].type shouldBe ValType.STRING_USER_AGNOSTIC
      }

      it("THEN cause has empty values list") {
        serializableThrowable.cause shouldNotBe null
        serializableThrowable.cause!!.values shouldBe emptyList()
      }
    }

    describe("fromThrowable with mixed AsgardBaseException and regular exception chain") {
      val rootCause = RuntimeException("root")
      val asgardCause = AsgardBaseException("asgard cause", rootCause, Val("causeVal", ValType.STRING_USER_AGNOSTIC))
      val outerException = RuntimeException("outer", asgardCause)
      val serializableThrowable = SerializableThrowable.fromThrowable(outerException)

      it("THEN AsgardBaseException values are captured at correct level") {
        serializableThrowable.values shouldBe emptyList()
        serializableThrowable.cause shouldNotBe null
        serializableThrowable.cause!!.values.size shouldBe 1
        serializableThrowable.cause!!.cause shouldNotBe null
        serializableThrowable.cause!!.cause!!.values shouldBe emptyList()
      }
    }

    describe("fromThrowable with exception without cause") {
      val exception = RuntimeException("no cause")
      val serializableThrowable = SerializableThrowable.fromThrowable(exception)

      it("THEN cause is null") {
        serializableThrowable.cause shouldBe null
      }
    }

    describe("fromThrowable with empty stack trace") {
      it("THEN stackTrace is empty string") {
        val exception = RuntimeException("test")
        exception.stackTrace = arrayOf() // Clear stack trace
        val result = SerializableThrowable.fromThrowable(exception)
        result.stackTrace shouldBe ""
      }
    }

    describe("fromThrowable with omitted stack trace in cause chain") {
      val innerException = TestExceptionWithOmittedStackTrace("inner with omitted stack")
      val outerException = RuntimeException("outer", innerException)
      val serializableThrowable = SerializableThrowable.fromThrowable(outerException)

      it("THEN outer exception has normal stack trace") {
        serializableThrowable.stackTrace shouldNotBe "[omitted]"
        serializableThrowable.stackTrace shouldNotBe ""
      }

      it("THEN inner cause has omitted stack trace") {
        serializableThrowable.cause shouldNotBe null
        serializableThrowable.cause!!.stackTrace shouldBe "[omitted]"
      }
    }

    describe("fromThrowable deduplicates stack frames between parent and cause") {
      // Helper functions to create exceptions at known call depths
      fun throwCause(): Nothing = throw IllegalStateException("cause exception")

      fun wrapWithOuter(): Nothing {
        try {
          throwCause()
        } catch (e: Exception) {
          throw RuntimeException("outer exception", e)
        }
      }

      it("THEN cause stackTrace does NOT contain frames that are in outer stackTrace") {
        val outerException =
          try {
            wrapWithOuter()
            null
          } catch (e: Exception) {
            e
          }!!

        val serializableThrowable = SerializableThrowable.fromThrowable(outerException)

        // Get the frames from outer and cause
        val outerFrames =
          serializableThrowable.stackTrace
            .lines()
            .filter { it.isNotBlank() }
            .toSet()
        val causeFrames =
          serializableThrowable.cause!!
            .stackTrace
            .lines()
            .filter { it.isNotBlank() }
            .toSet()

        // Cause frames should NOT overlap with outer frames (deduplication)
        val overlap = outerFrames.intersect(causeFrames)
        overlap shouldBe emptySet()
      }

      it("THEN cause stackTrace contains only unique frames (throwCause)") {
        val outerException =
          try {
            wrapWithOuter()
            null
          } catch (e: Exception) {
            e
          }!!

        val serializableThrowable = SerializableThrowable.fromThrowable(outerException)

        // The cause should have at least the throwCause frame
        serializableThrowable.cause!!.stackTrace shouldContain "throwCause"

        // But should NOT have test framework frames that are in outer
        // (those are the common suffix that should be deduplicated)
      }
    }

    describe("fromThrowable with deeply nested causes deduplicates at each level") {
      fun level3(): Nothing = throw IllegalArgumentException("level 3")

      fun level2(): Nothing {
        try {
          level3()
        } catch (e: Exception) {
          throw IllegalStateException("level 2", e)
        }
      }

      fun level1(): Nothing {
        try {
          level2()
        } catch (e: Exception) {
          throw RuntimeException("level 1", e)
        }
      }

      it("THEN no frame appears in more than one level of the cause chain") {
        val exception =
          try {
            level1()
            null
          } catch (e: Exception) {
            e
          }!!

        val serializableThrowable = SerializableThrowable.fromThrowable(exception)

        // Collect all frames from all levels as sets
        val level1Frames =
          serializableThrowable.stackTrace
            .lines()
            .filter { it.isNotBlank() }
            .toSet()
        val level2Frames =
          serializableThrowable.cause!!
            .stackTrace
            .lines()
            .filter { it.isNotBlank() }
            .toSet()
        val level3Frames =
          serializableThrowable.cause!!
            .cause!!
            .stackTrace
            .lines()
            .filter { it.isNotBlank() }
            .toSet()

        // Verify deduplication is working - inner causes should have very few frames
        // (just their unique throw point and immediate caller)
        level2Frames.size shouldBeLessThan 10
        level3Frames.size shouldBeLessThan 10

        // No overlap between level 1 and level 2
        val overlap12 = level1Frames.intersect(level2Frames)
        overlap12 shouldBe emptySet()

        // No overlap between level 2 and level 3
        val overlap23 = level2Frames.intersect(level3Frames)
        overlap23 shouldBe emptySet()

        // No overlap between level 1 and level 3
        val overlap13 = level1Frames.intersect(level3Frames)
        overlap13 shouldBe emptySet()
      }
    }
  })
