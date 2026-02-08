package com.thorg.core.visitHistory.integ.visitHistoryService

import com.asgard.core.file.FilePath
import com.asgard.core.lifecycle.use
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.RecordingCurrentMillisProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgKernelForTestsFactory
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking
import io.kotest.matchers.equals.shouldBeEqual
import io.kotest.matchers.nulls.shouldNotBeNull
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private var UNFOCUS_TIMESTAMP_ON_INIT = 0L
private lateinit var NOTE_ID: String
private lateinit var NOTE_PATH: FilePath

@OptIn(ExperimentalKotest::class)
class VisitHistoryReadFromCacheIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistoryReadFromCacheIntegTest::class)

      describe(VisitHistoryReadFromCacheIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("TEST: able to get visit history pair from cache after initialization") {

          describe("Sanity check") {
            it("note exists") {
              kernel.asserter.noteWithIdExistsInKernel(NOTE_ID)
            }
          }

          describe("WHEN we call for known pair") {
            val pair =
              kernel.visitHistoryService.getVisitPairFromCache(
                NOTE_ID,
              )

            it("it is not null") {
              pair.shouldNotBeNull()
            }

            it("has correct unfocus timestamp") {
              pair!!.unfocusTimestampMillis shouldBeEqual UNFOCUS_TIMESTAMP_ON_INIT
            }
          }
        }

        describe("TEST: to get visit history pair from cache after write") {
          describe("WHEN we wrote additional pair to visit history") {
            val recordedMillisProvider = RecordingCurrentMillisProvider()

            val focusTime = recordedMillisProvider.getCurrentMillisAndRecord()
            kernel.visitHistoryService.enqueueUnresolvedEvent(
              UnresolvedPendingVisitEvent(
                path = NOTE_PATH,
                action = VisitAction.FOCUS,
                timestampMillisSinceEpoch = focusTime,
              ),
            )
            delay(1)
            val unfocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
            kernel.visitHistoryService.enqueueUnresolvedEvent(
              UnresolvedPendingVisitEvent(
                path = NOTE_PATH,
                action = VisitAction.UNFOCUS,
                timestampMillisSinceEpoch = unfocusTime,
              ),
            )
            kernel.visitHistoryService.awaitUnfocusWriteCompletion()

            kernel.awaitZeroOutstandingEventsWithoutDelay()

            it("THEN new pair should be in cache") {
              val pairFromCache =
                kernel.visitHistoryService.getVisitPairFromCache(
                  NOTE_ID,
                )

              pairFromCache.shouldNotBeNull()
              pairFromCache.unfocusTimestampMillis shouldBeEqual unfocusTime
            }
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext = preTestInitializationFormExtraContext(),
      ),
  )

private fun preTestInitializationFormExtraContext(): ThorgTestContext =
  runBlocking {
    var directoryWorkspace: DirectoryWorkspace? = null

    ThorgKernelForTestsFactory
      .standard()
      .default()
      .invoke(
        ThorgTestContext(
          configOverrides =
            ConfigOverrides(
              visitationHistoryConfig =
                VisitationHistoryConfigImpl
                  .defaultForTests()
                  .withMinVisitHistoryThreshold(0.milliseconds),
            ),
        ),
      ).use { kernel ->
        val recordedMillisProvider = RecordingCurrentMillisProvider()

        val note1 = kernel.createNewNote("note-1")
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        kernel.visitHistoryService.enqueueUnresolvedEvent(
          UnresolvedPendingVisitEvent(
            path = note1.filePath,
            action = VisitAction.FOCUS,
            timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
          ),
        )
        delay(1)

        UNFOCUS_TIMESTAMP_ON_INIT = recordedMillisProvider.getCurrentMillisAndRecord()
        kernel.visitHistoryService.enqueueUnresolvedEvent(
          UnresolvedPendingVisitEvent(
            path = note1.filePath,
            action = VisitAction.UNFOCUS,
            timestampMillisSinceEpoch = UNFOCUS_TIMESTAMP_ON_INIT,
          ),
        )
        kernel.visitHistoryService.awaitUnfocusWriteCompletion()
        delay(1)

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        println(kernel.homeThorgDirectory)
        NOTE_ID = note1.id
        NOTE_PATH = note1.filePath
        directoryWorkspace = kernel.workspace().directoryWorkspace
      }

    ThorgTestContext(
      directoryWorkspace = directoryWorkspace!!,
      configOverrides =
        ConfigOverrides(
          visitationHistoryConfig =
            VisitationHistoryConfigImpl
              .defaultForTests()
              .withMinVisitHistoryThreshold(0.milliseconds),
        ),
    )
  }
