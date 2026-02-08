package com.asgard.core.threading

import com.asgard.core.threading.collections.MutableSynchronizedList
import com.asgard.core.threading.coordination.SyncFlags
import com.asgard.core.threading.parallel.runInParallel
import com.asgard.core.threading.parallel.runInParallelRethrowsFirstException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private class ParallelExecutorTestException(
  msg: String,
) : Exception(msg)

class ParallelExecutorTest :
  AsgardDescribeSpec({

    val out = outFactory.getOutForClass(ParallelExecutorTest::class)

    describe("ParallelExecutorIntegTest - runInParallelRethrowsFirstException") {

      it("basic execution sanity check/demo") {
        runTest {
          val testDispatcher = StandardTestDispatcher(testScheduler)
          val intsToAddTo1 = listOf(1, 2, 3, 4, 5)
          val delayPerEachMillis: Long = 100

          val tasks =
            intsToAddTo1.map {
              suspend {
                delay(delayPerEachMillis)

                1 + it
              }
            }

          val results =
            tasks.runInParallelRethrowsFirstException(
              timeout = 15.seconds,
              dispatcher = testDispatcher,
            )

          // Virtual time advances automatically in runTest
          // No need for explicit advanceTimeBy

          // Sanity test that results are as expected
          results shouldBe listOf(2, 3, 4, 5, 6)

          // No need to verify execution time with measureTime since we're using virtual time
          out.info("Test completed with virtual time scheduler")
        }
      }

      describe("exception handling") {
        describe("WHEN exception is thrown") {
          it("tasks that have ran prior to exception thrown should complete (others should not)") {
            runTest {
              val testDispatcher = StandardTestDispatcher(testScheduler)
              val list = listOf(1, 2, 3, 4, 5)
              val completed = MutableSynchronizedList<Int>()
              val flags = SyncFlags(outFactory)

              flags.registerIncompleteFlag("1")
              flags.registerIncompleteFlag("2")

              val flagsThatWontComplete = SyncFlags(outFactory)
              val past3Flags = "past-three"
              flagsThatWontComplete.registerIncompleteFlag(past3Flags)
              val tasks =
                list.map {
                  suspend {
                    if (it < 3) {
                      flags.completeFlag(it.toString())
                    }

                    if (it == 3) {
                      flags.waitForFlags(listOf("1", "2"))
                      throw ParallelExecutorTestException("intentional-exception-for-testing")
                    }

                    if (it > 3) {
                      flagsThatWontComplete.waitForFlags(listOf(past3Flags))
                    }

                    completed.add(it)
                    it
                  }
                }

              val thrownException =
                shouldThrow<ParallelExecutorTestException> {
                  // Set timeout prior to delay of tasks past 3.
                  tasks.runInParallelRethrowsFirstException(
                    timeout = 3.seconds,
                    dispatcher = testDispatcher,
                  )
                }

              // Only tasks 1 and 2 should have completed
              completed.toList().sorted() shouldBe listOf(1, 2)

              // Verify exception message
              thrownException.message shouldBe "intentional-exception-for-testing"
            }
          }
        }
      }

      describe("timeout behavior") {
        it("WHEN task exceeds the timeout THEN should throw TimeoutCancellationException and not complete task") {
          runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            // We use this list to confirm which tasks completed before the timeout.
            val completed = mutableListOf<Int>()

            // Create a list with a single task that will exceed the timeout.
            val tasks =
              listOf(
                suspend {
                  delay(150)
                  completed.add(1)
                  1
                },
              )

            // We pick a shorter timeout than the task's delay to force a timeout.
            shouldThrow<TimeoutCancellationException> {
              tasks.runInParallelRethrowsFirstException(
                timeout = 100.milliseconds,
                dispatcher = testDispatcher,
              )
            }

            // No need to delay - just verify completed is empty
            completed shouldBe emptyList()
          }
        }
      }
    }

    describe("ParallelExecutorIntegTest - runInParallel") {
      it("basic execution sanity check/demo") {
        runTest {
          val testDispatcher = StandardTestDispatcher(testScheduler)
          val intsToAddTo1 = listOf(1, 2, 3, 4, 5)
          val delayPerEachMillis: Long = 100

          val tasks =
            intsToAddTo1.map {
              suspend {
                delay(delayPerEachMillis)
                1 + it
              }
            }

          // Record starting virtual time
          val startTime = testScheduler.currentTime

          val results =
            tasks.runInParallel(
              timeout = 15.seconds,
              dispatcher = testDispatcher,
            )

          // Record ending virtual time
          val endTime = testScheduler.currentTime
          val virtualTimeTaken = endTime - startTime

          // Verify the virtual time taken is approximately the delay time
          // (should be close to delayPerEachMillis since tasks run in parallel)
          virtualTimeTaken shouldBeLessThan (delayPerEachMillis + 5)

          // Verify all results are successful and contain expected values
          results.map { it.getOrNull() } shouldBe listOf(2, 3, 4, 5, 6)

          out.info("Test completed with virtual time scheduler, virtual time taken: $virtualTimeTaken ms")
        }
      }

      describe("exception handling") {
        it("WHEN some tasks throw exceptions THEN they should be captured in Result.Failure") {
          runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val list = listOf(1, 2, 3, 4, 5)

            val tasks =
              list.map {
                suspend {
                  if (it % 2 == 0) {
                    throw ParallelExecutorTestException("intentional-exception-for-task-$it")
                  }
                  it
                }
              }

            val results =
              tasks.runInParallel(
                timeout = 3.seconds,
                dispatcher = testDispatcher,
              )

            // Odd-numbered tasks should succeed, even-numbered should fail
            results.size shouldBe 5

            // Check odd-numbered tasks (should succeed)
            results[0].getOrNull() shouldBe 1
            results[2].getOrNull() shouldBe 3
            results[4].getOrNull() shouldBe 5

            // Check even-numbered tasks (should fail)
            results[1].exceptionOrNull()!!.message shouldBe "intentional-exception-for-task-2"
            results[3].exceptionOrNull()!!.message shouldBe "intentional-exception-for-task-4"
          }
        }

        it("WHEN all tasks throw exceptions THEN all should be captured in Result.Failure") {
          runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val list = listOf(1, 2, 3)

            val tasks =
              list.map {
                suspend {
                  throw ParallelExecutorTestException("intentional-exception-for-task-$it")
                }
              }

            val results =
              tasks.runInParallel(
                timeout = 3.seconds,
                dispatcher = testDispatcher,
              )

            // All tasks should return failures
            results.size shouldBe 3
            results.all { it.isFailure } shouldBe true

            // Check specific exception messages
            results[0].exceptionOrNull()!!.message shouldBe "intentional-exception-for-task-1"
            results[1].exceptionOrNull()!!.message shouldBe "intentional-exception-for-task-2"
            results[2].exceptionOrNull()!!.message shouldBe "intentional-exception-for-task-3"
          }
        }
      }

      describe("timeout behavior") {
        it("WHEN task exceeds the timeout THEN should throw TimeoutCancellationException") {
          runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val completed = mutableListOf<Int>()

            val tasks =
              listOf(
                suspend {
                  delay(150)
                  completed.add(1)
                  1
                },
              )

            shouldThrow<TimeoutCancellationException> {
              tasks.runInParallel(
                timeout = 100.milliseconds,
                dispatcher = testDispatcher,
              )
            }

            completed shouldBe emptyList()
          }
        }

        it("WHEN some tasks complete before timeout THEN should still throw TimeoutCancellationException") {
          runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val completed = mutableListOf<Int>()

            val tasks =
              listOf(
                suspend {
                  delay(50)
                  completed.add(1)
                  1
                },
                suspend {
                  delay(200) // This will exceed timeout
                  completed.add(2)
                  2
                },
              )

            shouldThrow<TimeoutCancellationException> {
              tasks.runInParallel(
                timeout = 100.milliseconds,
                dispatcher = testDispatcher,
              )
            }

            // Only the first task should complete before timeout
            // Virtual time advances automatically to execute the first task
            completed shouldBe listOf(1)
          }
        }
      }
    }

    describe("ParallelExecutorIntegTest - List<TIn>.runInParallel extension function") {
      it("should apply the given function to each input in parallel") {
        runTest {
          val testDispatcher = StandardTestDispatcher(testScheduler)
          val inputs = listOf(1, 2, 3, 4, 5)
          val delayPerEachMillis: Long = 100

          // Function that squares the input value after a delay
          suspend fun square(input: Int): Int {
            delay(delayPerEachMillis)
            return input * input
          }

          // Record starting virtual time
          val startTime = testScheduler.currentTime

          val result =
            inputs.runInParallel(
              functionToParallelize = ::square,
              timeout = 15.seconds,
              dispatcher = testDispatcher,
            )

          // Record ending virtual time
          val endTime = testScheduler.currentTime
          val virtualTimeTaken = endTime - startTime

          // Verify the virtual time taken is approximately equal to the delay time
          // (should be close to delayPerEachMillis since tasks run in parallel)
          virtualTimeTaken shouldBeLessThan (delayPerEachMillis + 5)

          // Verify all inputs have been processed successfully
          result.successful.size shouldBe 5
          result.unsuccessful.size shouldBe 0

          // Verify results are correct
          val successOutputs = result.successful.map { it.output }
          successOutputs shouldBe listOf(1, 4, 9, 16, 25)

          // Verify inputs are associated with correct outputs
          result.successful.forEach { success ->
            success.output shouldBe success.input * success.input
          }
        }
      }

      describe("exception handling") {
        it("should separate successful and failed results") {
          runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val inputs = listOf(1, 2, 3, 4, 5)

            // Function that throws an exception for even numbers
            suspend fun processWithFailures(input: Int): Int {
              if (input % 2 == 0) {
                throw ParallelExecutorTestException("intentional-exception-for-input-$input")
              }
              return input * 10
            }

            val result =
              inputs.runInParallel(
                functionToParallelize = ::processWithFailures,
                timeout = 3.seconds,
                dispatcher = testDispatcher,
              )

            // Verify we have correct number of successes and failures
            result.successful.size shouldBe 3 // Odd numbers succeed
            result.unsuccessful.size shouldBe 2 // Even numbers fail

            // Verify successful outputs
            val successOutputs = result.successful.map { it.output }
            successOutputs shouldBe listOf(10, 30, 50)

            // Verify successful inputs
            val successInputs = result.successful.map { it.input }
            successInputs shouldBe listOf(1, 3, 5)

            // Verify failed inputs
            val failedInputs = result.unsuccessful.map { it.input }
            failedInputs shouldBe listOf(2, 4)

            // Verify exception messages
            result.unsuccessful.forEach { failure ->
              failure.exception.message shouldBe "intentional-exception-for-input-${failure.input}"
            }
          }
        }
      }

      describe("timeout behavior") {
        it("should throw TimeoutCancellationException when timeout is exceeded") {
          runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val inputs = listOf(1, 2, 3)
            val completed = MutableSynchronizedList<Int>()

            // Function with varying delays
            suspend fun processWithDelay(input: Int): Int {
              val delayTime = input * 100L
              delay(delayTime)
              completed.add(input)
              return input
            }

            // Set timeout less than the longest task
            shouldThrow<TimeoutCancellationException> {
              inputs.runInParallel(
                functionToParallelize = ::processWithDelay,
                timeout = 150.milliseconds,
                dispatcher = testDispatcher,
              )
            }

            // Only tasks 1 and 2 should have completed before timeout
            val completedList = completed.toList()
            completedList.size shouldBe 1
            completedList shouldBe listOf(1)
          }
        }
      }
    }
  })
