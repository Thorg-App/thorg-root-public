@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.*
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import com.asgard.core.out.sink.LogSink
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.reflect.KClass
import kotlin.time.Clock

/**
 * Using DescribeSpec instead of AsgardSpec to not
 * accidentally take the out factory of asgard describe spec.
 */
class OutGeneralTest :
  DescribeSpec({

    describe("OutGeneral logging functionality") {

      describe("basic logging") {
        it("should log messages when log level is met") {
          val out = TestableOutGeneral()

          out.log(LogLevel.INFO, "Test message")

          out.loggedMessages shouldHaveSize 1
          out.loggedMessages[0].apply {
            message shouldBe "Test message"
            logLevel shouldBe LogLevel.INFO
            values.shouldBeEmpty()
          }
        }

        it("should log messages with values") {
          val out = TestableOutGeneral()
          val testVal = Val("key", ValType.TEST_STRING)

          out.log(LogLevel.DEBUG, "Message with values", testVal)

          out.loggedMessages shouldHaveSize 1
          out.loggedMessages[0].apply {
            message shouldBe "Message with values"
            values shouldContainExactly listOf(testVal)
          }
        }

        it("should not log when log level is not met") {
          val logLevelProvider = TestLogLevelProvider(minLogLevel = LogLevel.WARN)
          val out = TestableOutGeneral(logLevelProvider = logLevelProvider)

          out.log(LogLevel.INFO, "This should not be logged")

          out.loggedMessages.shouldBeEmpty()
        }
      }

      describe("sequence number functionality") {
        it("should increment sequence numbers for each log") {
          val out = TestableOutGeneral()

          out.log(LogLevel.INFO, "First message")
          val firstSeqNum = out.loggedMessages[0].sequenceMetadata.sequenceNumBackend

          out.log(LogLevel.INFO, "Second message")
          val secondSeqNum = out.loggedMessages[1].sequenceMetadata.sequenceNumBackend

          out.log(LogLevel.INFO, "Third message")
          val thirdSeqNum = out.loggedMessages[2].sequenceMetadata.sequenceNumBackend

          // Sequence numbers should be strictly increasing
          (secondSeqNum!! - firstSeqNum!!) shouldBe 1
          (thirdSeqNum!! - secondSeqNum!!) shouldBe 1
        }

//      it("should handle deeply multi threaded calls"){
//        val out = TestableAbstractOut()
//
//        (0..100).forEach {
//          launch {
//            out.log(LogLevel.INFO, "Message $it")
//          }
//        }
//      }

        it("should maintain unique sequence numbers across multiple instances") {
          val out1 = TestableOutGeneral()
          val out2 = TestableOutGeneral()

          out1.log(LogLevel.INFO, "Message from out1")
          val seqNum1 = out1.loggedMessages[0].sequenceMetadata.sequenceNumBackend

          out2.log(LogLevel.INFO, "Message from out2")
          val seqNum2 = out2.loggedMessages[0].sequenceMetadata.sequenceNumBackend

          // Sequence numbers should be unique across instances
          seqNum2 shouldNotBe seqNum1
          (seqNum2!! - seqNum1!!) shouldBe 1
        }

        it("should handle concurrent logging with unique sequence numbers") {
          val out = TestableOutGeneral()
          val messageCount = 100

          // Launch multiple coroutines logging concurrently
          runBlocking {
            repeat(messageCount) { index ->
              launch {
                out.log(LogLevel.INFO, "Concurrent message $index")
              }
            }
          }

          out.loggedMessages shouldHaveSize messageCount

          // All sequence numbers should be unique
          val sequenceNumbers = out.loggedMessages.map { it.sequenceMetadata.sequenceNumBackend!! }.toSet()
          sequenceNumbers shouldHaveSize messageCount

          // Sequence numbers should be consecutive (though order might vary)
          val sortedSeqNums = sequenceNumbers.sorted()
          for (i in 1 until sortedSeqNums.size) {
            (sortedSeqNums[i] - sortedSeqNums[i - 1]) shouldBe 1
          }
        }
      }

      describe("timestamp functionality") {
        it("should record timestamp for each log") {
          val testClock = TestClock(1000L)
          val out = TestableOutGeneral(clock = testClock)

          out.log(LogLevel.INFO, "First message")
          val firstTimestamp = out.loggedMessages[0].sequenceMetadata.timestamp

          testClock.advance(500L)
          out.log(LogLevel.INFO, "Second message")
          val secondTimestamp = out.loggedMessages[1].sequenceMetadata.timestamp

          firstTimestamp.toEpochMilliseconds() shouldBe 1000L
          secondTimestamp.toEpochMilliseconds() shouldBe 1500L
        }
      }

      describe("class holding out") {
        it("should correctly record the class holding the out instance") {
          class TestClass

          val out = TestableOutGeneral(classHoldingOut = TestClass::class)

          out.log(LogLevel.INFO, "Test message")

          out.loggedMessages[0].clazz shouldBe TestClass::class.simpleName
        }
      }

      describe("lazy value computation") {
        it("should only compute values when log level is met") {
          val logLevelProvider = TestLogLevelProvider(minLogLevel = LogLevel.WARN)
          val out = TestableOutGeneral(logLevelProvider = logLevelProvider)

          var valueComputed = false
          val valueProvider = {
            valueComputed = true
            listOf(testVal())
          }

          out.log(LogLevel.INFO, "Message", valueProvider)

          valueComputed shouldBe false
          out.loggedMessages.shouldBeEmpty()
        }

        it("should compute values when log level is met") {
          val out = TestableOutGeneral()

          var valueComputed = false
          val valueProvider = {
            valueComputed = true
            listOf(testVal())
          }

          out.log(LogLevel.INFO, "Message", valueProvider)

          valueComputed shouldBe true
          out.loggedMessages shouldHaveSize 1
          out.loggedMessages[0].values shouldHaveSize 1
        }
      }

      describe("log level value providers") {
        it("should filter value providers based on their log levels") {
          val logLevelProvider = TestLogLevelProvider(minLogLevel = LogLevel.INFO)
          val out = TestableOutGeneral(logLevelProvider = logLevelProvider)

          var debugValueComputed = false
          var infoValueComputed = false
          var warnValueComputed = false

          val valueProviders =
            mapOf(
              LogLevel.DEBUG to {
                debugValueComputed = true
                listOf(testVal("debug"))
              },
              LogLevel.INFO to {
                infoValueComputed = true
                listOf(testVal("info"))
              },
              LogLevel.WARN to {
                warnValueComputed = true
                listOf(testVal("warn"))
              },
            )

          out.log(LogLevel.WARN, "Message with multiple value providers", valueProviders)

          // Only INFO and WARN values should be computed (not DEBUG)
          debugValueComputed shouldBe false
          infoValueComputed shouldBe true
          warnValueComputed shouldBe true

          out.loggedMessages shouldHaveSize 1
          // Values should be sorted by log level (highest first)
          out.loggedMessages[0].values shouldHaveSize 2
          out.loggedMessages[0].values[0] shouldBe testVal("warn")
          out.loggedMessages[0].values[1] shouldBe testVal("info")
        }

        it("should not log anything if main log level is not met") {
          val logLevelProvider = TestLogLevelProvider(minLogLevel = LogLevel.ERROR)
          val out = TestableOutGeneral(logLevelProvider = logLevelProvider)

          var valueComputed = false
          val valueProviders =
            mapOf(
              LogLevel.INFO to {
                valueComputed = true
                listOf(testVal())
              },
            )

          out.log(LogLevel.WARN, "Message", valueProviders)

          valueComputed shouldBe false
          out.loggedMessages.shouldBeEmpty()
        }
      }

      describe("out consumers") {
        it("should notify all consumers when log level is met") {
          val consumer1 = TestOutConsumer()
          val consumer2 = TestOutConsumer()
          val out = TestableOutGeneral(outConsumers = listOf(consumer1, consumer2))

          out.log(LogLevel.INFO, "Test message")

          consumer1.consumedMessages shouldHaveSize 1
          consumer2.consumedMessages shouldHaveSize 1

          consumer1.consumedMessages[0].message shouldBe "Test message"
          consumer2.consumedMessages[0].message shouldBe "Test message"
        }

        it("should not notify consumers when log level is not met") {
          val consumer = TestOutConsumer()
          val logLevelProvider = TestLogLevelProvider(minLogLevel = LogLevel.ERROR)
          val out =
            TestableOutGeneral(
              outConsumers = listOf(consumer),
              logLevelProvider = logLevelProvider,
            )

          out.log(LogLevel.WARN, "This should not reach consumers")

          consumer.consumedMessages.shouldBeEmpty()
        }

        it("should provide complete OutDataLine to consumers") {
          val consumer = TestOutConsumer()
          val testClock = TestClock(2000L)
          val out =
            TestableOutGeneral(
              clock = testClock,
              outConsumers = listOf(consumer),
            )

          val testVal = testVal("test")
          out.log(LogLevel.INFO_HIGHLIGHT, "Test message", testVal)

          consumer.consumedMessages shouldHaveSize 1
          consumer.consumedMessages[0].apply {
            sequenceMetadata.sequenceNumBackend shouldNotBe null
            sequenceMetadata.timestamp.toEpochMilliseconds() shouldBe 2000L
            clazz shouldBe TestableOutGeneral::class.simpleName
            logLevel shouldBe LogLevel.INFO_HIGHLIGHT
            message shouldBe "Test message"
            values shouldContainExactly listOf(testVal)
          }
        }
      }

      describe("different log levels") {
        it("should handle all log levels correctly") {
          val out = TestableOutGeneral()

          val levels =
            listOf(
              LogLevel.DEBUG,
              LogLevel.INFO_CHATTER,
              LogLevel.INFO_VERBOSE,
              LogLevel.INFO,
              LogLevel.INFO_HIGHLIGHT,
              LogLevel.DATA_ERROR,
              LogLevel.WARN,
              LogLevel.ERROR,
            )

          levels.forEach { level ->
            out.log(level, "Message at $level")
          }

          out.loggedMessages shouldHaveSize levels.size
          out.loggedMessages.map { it.logLevel } shouldContainExactly levels
        }
      }

      describe("edge cases") {
        it("should handle empty message") {
          val out = TestableOutGeneral()

          out.log(LogLevel.INFO, "")

          out.loggedMessages shouldHaveSize 1
          out.loggedMessages[0].message shouldBe ""
        }

        it("should handle empty values list") {
          val out = TestableOutGeneral()

          out.log(LogLevel.INFO, "Message", *emptyArray<Val>())

          out.loggedMessages shouldHaveSize 1
          out.loggedMessages[0].values.shouldBeEmpty()
        }

        it("should handle empty value provider") {
          val out = TestableOutGeneral()

          out.log(LogLevel.INFO, "Message") { emptyList() }

          out.loggedMessages shouldHaveSize 1
          out.loggedMessages[0].values.shouldBeEmpty()
        }

        it("should handle very long messages") {
          val out = TestableOutGeneral()
          val longMessage = "x".repeat(10000)

          out.log(LogLevel.INFO, longMessage)

          out.loggedMessages shouldHaveSize 1
          out.loggedMessages[0].message shouldBe longMessage
        }

        it("should handle many values") {
          val out = TestableOutGeneral()
          val manyValues = (1..100).map { testVal("value$it") }

          out.log(LogLevel.INFO, "Message with many values", *manyValues.toTypedArray())

          out.loggedMessages shouldHaveSize 1
          out.loggedMessages[0].values shouldHaveSize 100
        }
      }
    }
  })

private fun testVal(value: String = "key"): Val = Val(value, ValType.TEST_STRING)

/**
 * Test implementation of OutGeneral that captures logged messages
 */
private class TestableOutGeneral(
  clock: Clock = Clock.System,
  classHoldingOut: KClass<*> = TestableOutGeneral::class,
  outConsumers: List<OutConsumer> = emptyList(),
  logLevelProvider: LogLevelProvider = LogLevelProvider.LOG_ALWAYS,
) {
  val loggedMessages = mutableListOf<OutDataLine>()

  private val testLogSink =
    object : LogSink {
      override suspend fun logImpl(outDataLine: OutDataLine) {
        loggedMessages.add(outDataLine)
      }

      override suspend fun close() {
      }
    }

  private val outGeneral =
    OutGeneral(clock, classHoldingOut, outConsumers, logLevelProvider, testLogSink, LogBackup.STDERR_INSTANCE)

  suspend fun log(
    logLevel: LogLevel,
    message: String,
    vararg values: Val,
  ) {
    outGeneral.log(logLevel, message, *values)
  }

  suspend fun log(
    logLevel: LogLevel,
    message: String,
    values: () -> List<Val>,
  ) {
    outGeneral.log(logLevel, message, values)
  }

  suspend fun log(
    logLevel: LogLevel,
    message: String,
    valueProviders: Map<LogLevel, () -> List<Val>>,
  ) {
    outGeneral.log(logLevel, message, valueProviders)
  }
}

/**
 * Test OutConsumer that captures consumed messages
 */
private class TestOutConsumer : OutConsumer {
  val consumedMessages = mutableListOf<OutDataLine>()

  override suspend fun consume(outDataLine: OutDataLine) {
    consumedMessages.add(outDataLine)
  }
}

/**
 * Mock clock for testing timestamp consistency
 */
private class TestClock(
  private var currentTime: Long = 0L,
) : Clock {
  override fun now() = kotlin.time.Instant.fromEpochMilliseconds(currentTime)

  fun advance(millis: Long) {
    currentTime += millis
  }
}
