package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.util.time.Stopwatch
import com.asgard.testTools.isEnduranceTestEnabled
import com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance.util.getHealthVerifier
import com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance.util.preCopyNotesToStagingDir
import com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance.util.verifyHealth
import com.thorg.sla.impl.ThorgSLA
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

/**
 * This test does not have settling after each step the main thing that we are testing
 * with this is that there are nothing logged at or above DATA_ERROR and that our
 * resources health checker is happy.
 *
 * Corresponding note: [EnduranceWithoutSettling](thorg://notes/74e9n0g2drfwot0lcqyv2li)
 * */
@OptIn(ExperimentalKotest::class)
@AnchorPoint("anchor_point.UHU4syTU2xhmGhQBh5jAzQNr")
class NotesAddModifyDeleteWithoutSettlingAfterEachStepEnduranceTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(NotesAddModifyDeleteWithoutSettlingAfterEachStepEnduranceTest::class)
      val simpleClassName = NotesAddModifyDeleteWithoutSettlingAfterEachStepEnduranceTest::class.simpleName!!

      describe("test_class=[$simpleClassName]").config(isEnduranceTestEnabled()) {
        val enduranceConfig = ThorgSLA.ThorgEnduranceSLA.addModifyDeleteConfigWithoutSettlingAfterEachStep

        it("test_class=[$simpleClassName] for enduranceConfig=[$enduranceConfig]") {
          val healthVerifier = getHealthVerifier(enduranceConfig.healthVerifierThresholds)
          val preCopied = preCopyNotesToStagingDir(enduranceConfig.howManyNotes)
          val howManyNotes = enduranceConfig.howManyNotes

          val stopwatch = Stopwatch().start()
          while (stopwatch.elapsed() < enduranceConfig.howLongToEndure) {
            out.infoHighlight("Starting: Create new notes in vault. (howManyNotes=[$howManyNotes])")
            preCopied.stagedAsIs.copyToDestinationDirectory()

            out.infoHighlight("Starting: Modify notes in vault. (howManyNotes=[$howManyNotes])")
            val reversedIDNotes = preCopied.appendedReverseId.copyToDestinationDirectory()

            withClue("We should have the same number of notes to process for deletion as in our config") {
              reversedIDNotes.searchTestNotes.size shouldBe howManyNotes
            }
            out.infoHighlight("Starting: Delete notes in vault. (howManyNotes=[$howManyNotes])")
            reversedIDNotes.searchTestNotes.forEach { note ->
              note.file.delete()
            }

            verifyHealth(out, healthVerifier)
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forEnduranceTest(),
  )
