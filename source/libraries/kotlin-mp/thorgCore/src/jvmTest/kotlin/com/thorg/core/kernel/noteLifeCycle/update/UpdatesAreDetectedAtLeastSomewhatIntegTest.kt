package com.thorg.core.kernel.noteLifeCycle.update

import com.asgard.core.util.uuidFactory
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.Constants
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import kotlinx.coroutines.delay
import kotlin.test.fail

/** Test to make sure that file updates outside of Thorg are detected with regular wire up.
 *
 *  The somewhat part is because OS can fail to send updates.
 *  Hence, this is somewhat a best effort approach.*/
@Suppress("ClassName")
@OptIn(ExperimentalKotest::class)
class UpdatesAreDetectedAtLeastSomewhatIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(UpdatesAreDetectedAtLeastSomewhatIntegTest::class)

      describe(UpdatesAreDetectedAtLeastSomewhatIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {
        val note1 = kernel.createNewNote("note1", "content-1")
        awaitKernelSettled()

        it("WHEN note is modified on disk directly without going through thorg, then at least some of the time OS let's us know") {

          val uuid = uuidFactory().randomUUID()

          val howManyMaxAttempts = 3
          for (i in 1..howManyMaxAttempts) {
            note1.file.appendText(uuid)
            // We need to give OS time to pick up the change and notify thorg about it.
            delay(Constants.TestConstants.Delay.FOR_EVENT_SYSTEM_TO_RECEIVE_FILE_CHANGE_EVENT)
            awaitKernelSettled()

            if (kernel.asserter.isSearchableByString(uuid)) {
              return@it
            }
          }

          fail("Expected that at least once within [$howManyMaxAttempts] attempts the note update would be detected and indexed, but it was not.")
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
