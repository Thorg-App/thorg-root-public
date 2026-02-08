package com.asgard.core.threading.delayedTaskScheduler

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.platform.AppRuntime
import com.asgard.core.threading.atomic.AsgardAtomicLong
import com.asgard.core.threading.collections.MutableSynchronizedList
import com.asgard.core.threading.scope.TopCoroutineScope
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.extensionMethods.awaitQuick
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalKotest::class)
class DelayedTaskSchedulerJvmTest :
  AsgardDescribeSpec(
    {

      describe("close") {
        it("Close properly cancels all pending tasks") {
          val scheduler = createScheduler()

          val runCounter = AsgardAtomicLong(0)

          // Schedule tasks with various delays
          repeat(10) { i ->
            scheduler.schedule((200).milliseconds) {
              runCounter.incrementAndGet()
            }
          }

          delay(10.milliseconds) // Let some time pass but not enough for tasks to run
          scheduler.close()
          delay(300.milliseconds) // Wait past when all tasks would have run

          runCounter.get() shouldBe 0L
        }
      }

      describe("DelayedTaskSchedulerJvmTest").config(isIntegTestEnabled()) {
        val scheduler = createScheduler()

        describe("Scheduled task that is cancelled does NOT run") {
          val runCounter = AsgardAtomicLong(0)

          val scheduled =
            scheduler.schedule(50.milliseconds) {
              runCounter.incrementAndGet()
            }
          scheduled.isCompleted shouldBe false
          scheduled.abort()

          it("Is completed is marked as true right away") {
            scheduled.isCompleted shouldBe true
          }

          it("We delay to make sure task would have had time to run if not cancelled") {
            delay(100.milliseconds)
          }

          it("The task never ran") {
            runCounter.get() shouldBe 0L
          }

          it("If we await on the handle we should get a cancellation exception thrown to us") {
            val exc =
              shouldThrow<kotlinx.coroutines.CancellationException> {
                scheduled.await(1.seconds)
              }

            exc.message shouldBe "Task was aborted"
          }
        }

        it("Run task with 0 delay") {
          val runCounter = AsgardAtomicLong(0)

          val scheduled =
            scheduler.schedule(0.milliseconds) {
              runCounter.incrementAndGet()
            }

          scheduled.await(1.seconds)

          runCounter.get() shouldBe 1L
        }

        describe("WHEN we schedule 2 tasks with out of order delays") {
          val results = MutableSynchronizedList<String>()

          var task1: AbortableHandle? = null
          val job1 =
            async {
              // Schedule 100 ms first
              task1 =
                scheduler.schedule(100.milliseconds) {
                  results.add("100-ms")
                }
              task1.isCompleted shouldBe false
              task1.awaitQuick()
            }

          var task2: AbortableHandle? = null
          val job2 =
            async {
              // Then schedule 10 ms
              task2 =
                scheduler.schedule(10.milliseconds) {
                  results.add("10-ms")
                }
              task2.isCompleted shouldBe false
              task2.awaitQuick()
            }

          job1.await()
          job2.await()

          it("The one with shorter delay runs first") {
            results.toList() shouldBe listOf("10-ms", "100-ms")
          }

          it("Both tasks complete") {
            task1!!.isCompleted shouldBe true
            task2!!.isCompleted shouldBe true
          }
        }

        it("Multiple tasks scheduled simultaneously execute correctly") {
          val results = MutableSynchronizedList<Int>()
          val expectedTaskCount = 100

          // Schedule many tasks at once
          val handles =
            (1..expectedTaskCount).map { i ->
              scheduler.schedule(1.milliseconds) {
                results.add(i)
              }
            }

          delay(100.milliseconds)
          results.toList().size shouldBe expectedTaskCount
        }

        it("Await blocks until task completes") {
          val result = AsgardAtomicLong(0L)

          val handle =
            scheduler.schedule(50.milliseconds) {
              result.set(1)
            }

          handle.await(1.seconds)
          result.get() shouldBe 1
        }

        it("Await returns immediately for aborted task") {
          val handle =
            scheduler.schedule(100.milliseconds) {
              throw IllegalStateException("This should not run")
            }

          handle.abort()

          val startTime = System.currentTimeMillis()
          shouldThrow<kotlinx.coroutines.CancellationException> {
            handle.await(1.seconds)
          }
          val elapsed = System.currentTimeMillis() - startTime

          elapsed shouldBeLessThan 50 // Should return almost immediately
        }

        it("Task throwing exception doesn't crash scheduler") {
          val successfulTaskCount = AsgardAtomicLong(0)

          val exc =
            shouldThrow<RuntimeException> {
              scheduler
                .schedule(1.milliseconds) {
                  throw RuntimeException("Test exception")
                }.awaitQuick()
            }
          exc.message shouldBe "Test exception"

          scheduler
            .schedule(20.milliseconds) {
              successfulTaskCount.incrementAndGet()
            }.awaitQuick()

          successfulTaskCount.get() shouldBe 1 // Scheduler continued working
        }

        it("  Await propagates exceptions from failed tasks") {
          val msg = "Task-failed-1"

          val handle =
            scheduler.schedule(10.milliseconds) {
              throw IllegalStateException(msg)
            }

          val exc =
            shouldThrow<IllegalStateException> {
              handle.await(1.seconds)
            }

          exc.message shouldBe msg
        }

        it("Zero delay executes almost immediately") {
          val executed = AsgardAtomicLong(0)

          withTimeout(20.milliseconds) {
            scheduler
              .schedule(0.milliseconds) {
                executed.set(1)
              }.awaitQuick()
          }

          executed.get() shouldBe 1
        }

        it("Multiple aborts on same handle are idempotent") {
          val handle =
            scheduler.schedule(100.milliseconds) {
              // Should not run
            }

          handle.abort()
          handle.abort() // Second abort should be safe
          handle.abort() // Third abort should be safe

          // Should not throw or cause issues
        }

        describe("active handles clean up testing") {
          it("Handles clean up of very long delays without leaving garbage in active handles") {
            val handle =
              scheduler.schedule(24.hours) {
                // Very long delay
              }

            scheduler.activeHandles.size shouldBe 1

            handle.abort() // Should clean up properly

            scheduler.activeHandles.size shouldBe 0
            // Verify no resource leaks
          }

          it("Completed tasks are removed from activeHandles") {
            // Use reflection or package-private access to check activeHandles size
            val initialSize = scheduler.activeHandles.size

            val handle =
              scheduler.schedule(1.milliseconds) {
                // Quick task
              }

            delay(5.milliseconds)
            handle.await(1.seconds)

            val finalSize = scheduler.activeHandles.size
            finalSize shouldBe initialSize
          }
        }

        it("Handles high load with many rapid schedule/abort cycles") {
          val successCount = AsgardAtomicLong(0)
          val abortCount = AsgardAtomicLong(0)

          repeat(1000) { i ->
            val minBarDelay = 10
            val handle =
              scheduler.schedule(((i % 100) + minBarDelay).milliseconds) {
                successCount.incrementAndGet()
              }

            if (i % 3 == 0) {
              handle.abort()

              abortCount.incrementAndGet()
            }
          }

          delay(200.milliseconds)

          (successCount.get() + abortCount.get()) shouldBe 1000
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DONT_VERIFY,
      ),
  )

private fun AsgardDescribeSpec.createScheduler(): DelayedTaskSchedulerJvm =
  DelayedTaskSchedulerJvm(
    TopCoroutineScope.default(dispatcherProvider(AppRuntime.JVM_NON_MOBILE), outFactory),
    outFactory,
  )
