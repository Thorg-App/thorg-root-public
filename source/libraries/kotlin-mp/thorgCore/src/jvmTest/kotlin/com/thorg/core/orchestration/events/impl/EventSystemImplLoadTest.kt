package com.thorg.core.orchestration.events.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.extensions.splitIntoChunks
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.OutFactory
import com.asgard.core.threading.collections.MutableSynchronizedList
import com.asgard.core.threading.coordination.CountDownLatch
import com.asgard.core.threading.parallel.runInParallelRethrowsFirstException
import com.asgard.core.util.time.Stopwatch
import com.asgard.core.util.time.toDurationStats
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.testutil.TF
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlin.system.measureTimeMillis
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

private val testConfigs =
  listOf(
    Config(
      howManyEvents = 20000,
      delayOnEachEventProcessing = null,
      timeout =
        Timeout(
          forProcessing = 3.seconds,
        ),
    ),
    Config(
      2000,
      delayOnEachEventProcessing = 1.milliseconds,
      timeout =
        Timeout(
          forProcessing = 4.seconds,
        ),
    ),
  )

private data class Config(
  val howManyEvents: Int,
  /**
   * How many tasks to split the events into.
   *
   * (Context: I saw 43 thread ids when running NoteBatchCreateLoadTest with 100 items)
   * */
  val howManySenderTasks: Int = 50,
  val delayOnEachEventProcessing: Duration?,
  val timeout: Timeout,
)

private data class Timeout(
  val forEmission: Duration = 1.seconds,
  val forProcessing: Duration,
)

@OptIn(ExperimentalKotest::class)
class EventSystemImplLoadTest :
  AsgardDescribeSpec(
    {
      val out = outFactory.getOutForClass(EventSystemImplLoadTest::class)

      describe("EventSystemImplLoadTest").config(isLoadTestEnabled()) {
        val eventSystem = EventSystemImpl(outFactory = outFactory, TF.scope)

        testConfigs.forEach { config ->

          it("Test emission and processing of events for $config") {

            val listener =
              SlowProcessorFileChangeEventListener(
                outFactory,
                delayOnEachEvent = config.delayOnEachEventProcessing,
                config.howManyEvents,
              )

            eventSystem.registerToListenForEvent(listener)
            val eventsToEmit =
              (1..(config.howManyEvents))
                .map { idx ->
                  FileNotificationEvent(
                    filePath = "/tmp/file-$idx",
                    updateType = FileWatcherEventType.FileModified,
                  )
                }

            val emissionTasks =
              eventsToEmit
                .splitIntoChunks(config.howManySenderTasks)
                .map {
                  suspend {
                    it.forEach {
                      eventSystem.enqueueEventForEmission(it)
                    }
                  }
                }

            withClue("Failed to emit events in time") {
              val millisToEmit =
                measureTimeMillis {
                  emissionTasks.runInParallelRethrowsFirstException(config.timeout.forEmission)
                }
              out.info("Took ${millisToEmit}ms to emit ${config.howManyEvents} events")
            }

            withClue("Failed to process events in time") {
              // Now let's wait for events to be caught by our listener.
              listener.countDownLatch.await(timeout = config.timeout.forProcessing)
            }
            out.info(
              "duration-stats-after-await",
              Val(listener.durationStats(), ValType.DURATION_STATS),
            )

            listener.caughtEvents.size() shouldBe config.howManyEvents

            withClue("Caught events should contain all events we emitted") {
              val caughtPaths =
                listener.caughtEvents
                  .toList()
                  .map { it.filePath.absoluteNormalizedPathStr }
                  .sorted()
              val expectedPaths = eventsToEmit.map { it.filePath.absoluteNormalizedPathStr }.sorted()

              caughtPaths shouldBe expectedPaths

              out.info("Caught ${listener.caughtEvents.size()} events.")
            }
          }
        }
      }
    },
    AsgardDescribeSpecConfig(
      overrideLogLevelProvider = LogLevelProvider.INFO,
    ),
  )

private class SlowProcessorFileChangeEventListener(
  outFactory: OutFactory,
  private val delayOnEachEvent: Duration?,
  private val desiredNumOfEvents: Int,
) : EventListener {
  val out = outFactory.getOutForClass(SlowProcessorFileChangeEventListener::class)
  val caughtEvents = MutableSynchronizedList<FileNotificationEvent>()
  val durations = MutableSynchronizedList<Duration>()
  val countDownLatch =
    CountDownLatch(
      desiredNumOfEvents,
    ) {
      durationStats().toJson()
    }

  suspend fun durationStats() = durations.toList().toDurationStats()

  override val sourceComponentName: String
    get() = SlowProcessorFileChangeEventListener::class.simpleName!!

  override val eventTypes: Set<EventType>
    get() = setOf(EventType.FileNotification)

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false

  override val eventHandler: suspend (rawEvent: Event) -> Unit
    get() = { rawEvent: Event ->
      val actualDuration =
        measureTime {
          val stopwatch = Stopwatch.standardStarted()

          while (delayOnEachEvent != null && stopwatch.elapsed() < delayOnEachEvent) {
            // Spin wait - do nothing;
            //
            // Do not add delay here as that will throw off our timing SLAs, as delay
            // can take longer than requested.
            // Reference: https://www.glassthought.com/notes/p8nycs37b0p8mole7a9fkl6/
          }
        }

      durations.add(actualDuration)
      caughtEvents.add(rawEvent as FileNotificationEvent)
      countDownLatch.countDown()
    }
}
