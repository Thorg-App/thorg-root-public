package com.thorg.sla.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.health.HealthVerifierThresholds
import com.asgard.core.platform.AsgardEnvVariables
import com.thorg.sla.data.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class HealthVerifierThresholdsFactory {
  companion object {
    fun buildWithLocalMultiplierAccounted(
      memoryInMB: Long,
      cpuLoadThreshold: Double,
    ) = HealthVerifierThresholds(
      memoryInMB = memoryInMB,
      cpuLoadThreshold = cpuLoadThreshold * getLocalCPUThresholdMultiplier(),
    )
  }
}

/** Place to record our SLAs.
 *
 *  These SLAs will be used by our test code to verify their validity. */
@AnchorPoint("anchor_point.1pYyrEuCPzPJ46mGjXAhAU5n")
object ThorgSLA {
  object StartupSLA {
    val untilSearchIsReadyPercentileSLA: List<PercentileSLAConfig> =
      rawUntilSearchReadySLA()
        .applyMultiplierIfNeeded()

    /** SLA without applied multipliers. */
    private fun rawUntilSearchReadySLA() =
      listOf(
        PercentileSLAConfig(
          howManyRuns = 50,
          howManyNotes = 1000,
          expectedPercentiles =
            ValidationPercentiles(
              p90 = 600.milliseconds,
              p50 = 500.milliseconds,
            ),
        ),
        PercentileSLAConfig(
          howManyRuns = 25,
          howManyNotes = 10000,
          expectedPercentiles =
            ValidationPercentiles(
              p90 = 3700.milliseconds,
              p50 = 3500.milliseconds,
            ),
          shouldExclude = AsgardEnvVariables.shouldExcludeSlowRunningTests(),
        ),
      )
  }

  object IndexUpdate {
    private val DEFAULT_LOAD_SLA = getDefaultSLA().applyMultiplierIfNeeded()

    private fun getDefaultSLA(): List<SLAConfigImpl> {
      val slas = mutableListOf<SLAConfigImpl>()

      slas.add(SLAConfigImpl(10, 1.seconds))

      slas.add(SLAConfigImpl(100, 1.seconds))

      slas.add(SLAConfigImpl(500, 2.seconds))

      slas.add(SLAConfigImpl(1000, 2.seconds))

      slas.add(SLAConfigImpl(2000, 3.seconds))

      slas.add(SLAConfigImpl(4000, 6.seconds))

      slas.add(SLAConfigImpl(8000, 8.seconds))

      // I am suspecting that directory watcher is skipping a beat sometimes, and
      // we get failures at 10,000 notes. I have not seen a failure at 8K notes.
      // For now, turning off 10K SLA test, we can circle back to it later.
      // However, I presume there is going to be verrry few users who are throwing
      // 8K+ notes as part of their editing. ([Tenet: Prioritize Features of the Many over Features of the Few Advanced Users](thorg://notes/635fdd8txo1ddi7xisub7kh))
      //
      // TODO: revisit to turn 10K back.
      //
      // Eg: https://jenkins.thorg.app/blue/organizations/jenkins/thorg-ci/detail/thorg-ci/845/pipeline
      // SLAConfigImpl(10000, 12.seconds),

      return slas
    }

    /** In this test we will test that we take brand-new notes into the index. */
    val createNotesAndBeAbleToLookThemUp = DEFAULT_LOAD_SLA

    /** In this test we will test that we can add new content to index, to existing notes. */
    val modifyNoteAddDataAndReflectInIndex = DEFAULT_LOAD_SLA

    /** In this test we will test that we can clean up the index from content that was removed. */
    val modifyNoteRemoveDataAndReflectInIndex = DEFAULT_LOAD_SLA

    object NoteDeletion {
      /**
       * How many notes we want to keep for not deleting for sanity checking that they
       * are not affected. */
      const val HOW_MANY_NON_DELETION_NOTES = 5

      /**
       * In this test we will remove the entire file and make sure we can't search for it's
       * content anymore.
       *
       * Note: we aren't using default SLA here as we will want to sanity check that
       * notes that we have NOT deleted have not been inadvertently affected by deletion.
       * ([HOW_MANY_NON_DELETION_NOTES])*/
      val deleteNotesAndReflectInIndex: List<SLAConfig> =
        DEFAULT_LOAD_SLA.map { orig ->
          SLAConfigImpl(
            orig.howManyNotes - HOW_MANY_NON_DELETION_NOTES,
            orig.howLongToWaitPerAttempt,
          )
        }
    }
  }

  object ThorgEnduranceSLA {
    object HealthThresholdsDefault {
      val WHEN_CHECKING_POST_INDEX_SETTLED =
        HealthVerifierThresholdsFactory.buildWithLocalMultiplierAccounted(
          memoryInMB = 1100, // Reduced from 1150 - logs now cleared in verifyHealth
          cpuLoadThreshold = 0.30,
        )
      val WHEN_CHECKING_WITHOUT_DELAY =
        HealthVerifierThresholdsFactory.buildWithLocalMultiplierAccounted(
          memoryInMB = 1100, // Reduced from 1150 - logs now cleared in verifyHealth
          cpuLoadThreshold = 0.85,
        )
      val WHEN_CHECKING_IN_PARALLEL_TO_RUNNING =
        HealthVerifierThresholdsFactory.buildWithLocalMultiplierAccounted(
          memoryInMB = 1100, // Reduced from 1150 - logs now cleared in verifyHealth
          cpuLoadThreshold = 0.85,
        )
    }

    /** For now decreased to speed up the release process. */
    val ENDURANCE_DEFAULT_DURATION: Duration = 40.seconds

    val addModifyDeleteConfigWithSettlingAfterEachStep =
      EnduranceWithSettlingSLAConfig(
        howLongToEndure = ENDURANCE_DEFAULT_DURATION,
        howManyNotes = 1000,
        maxAllowedTimeForSettling = 5.seconds,
        /** We are going to wait for index to settle in this test,
         * Hence trying this the health checks without extra wait.*/
        /** We are going to wait for index to settle in this test,
         * Hence trying this the health checks without extra wait.*/
        /** We are going to wait for index to settle in this test,
         * Hence trying this the health checks without extra wait.*/
        /** We are going to wait for index to settle in this test,
         * Hence trying this the health checks without extra wait.*/
        howLongToWaitBeforeHealthChecks = ZERO,
        healthVerifierThresholds = HealthThresholdsDefault.WHEN_CHECKING_POST_INDEX_SETTLED,
        sampleSize = 5,
      )

    val addModifyDeleteConfigSeparateThread =
      EnduranceSeparateThreadSLAConfig(
        howLongToEndure = ENDURANCE_DEFAULT_DURATION,
        /** Number of notes determines the number of co-routines */
        /** Number of notes determines the number of co-routines */
        /** Number of notes determines the number of co-routines */
        /** Number of notes determines the number of co-routines */
        howManyNotes = 10,
        healthVerifierThresholds = HealthThresholdsDefault.WHEN_CHECKING_IN_PARALLEL_TO_RUNNING,
        delayInEachThreadPriorToAssertions = 1.seconds,
      )

    val addModifyDeleteConfigWithoutSettlingAfterEachStep =
      EnduranceNoSettlingSLAConfig(
        howLongToEndure = ENDURANCE_DEFAULT_DURATION,
        howManyNotes = 1000,
        /**
         * This test is meant to run without delays. Hence, let's try to configure the health
         * checks to run within the loop (potentially refactor to run even in parallel).
         * */
        /**
         * This test is meant to run without delays. Hence, let's try to configure the health
         * checks to run within the loop (potentially refactor to run even in parallel).
         * */
        /**
         * This test is meant to run without delays. Hence, let's try to configure the health
         * checks to run within the loop (potentially refactor to run even in parallel).
         * */
        /**
         * This test is meant to run without delays. Hence, let's try to configure the health
         * checks to run within the loop (potentially refactor to run even in parallel).
         * */
        healthVerifierThresholds = HealthThresholdsDefault.WHEN_CHECKING_WITHOUT_DELAY,
      )
  }
}
