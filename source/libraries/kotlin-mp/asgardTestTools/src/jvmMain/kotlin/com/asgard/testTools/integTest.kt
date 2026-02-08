package com.asgard.testTools

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.out.ConsoleColor
import com.asgard.core.testTools.out.consoleOut
import com.asgard.core.testTools.ssh.SSHServerValidator
import com.asgard.core.util.envBooleanDefaultFalse
import com.asgard.core.util.system
import kotlinx.coroutines.runBlocking

/**
 * 1. Run: export ASGARD_RUN_INTEG_TESTS=true
 * 2. Close all IntelliJ Instances.
 * 3. Restart intellij from the terminal window where you ran the above command.
 *
 * Related note: [integration-test](thorg://notes/v39ros7fs0llk7r17iss4xt)
 *
 * @param simplifiedOSSpecific when this is set we will only run the test if its on
 * the fitting platform Windows->Windows mac&linux -> Unixy
 * */
// [integration-test](thorg://notes/v39ros7fs0llk7r17iss4xt)
fun isIntegTestEnabled(simplifiedOSSpecific: SimplifiedOS? = null): Boolean {
  if (simplifiedOSSpecific != null) {
    if (SimplifiedOS.get() != simplifiedOSSpecific) {
      return false
    }
  }

  return isIntegLikeEnvVariableEnabled(
    "ASGARD_RUN_INTEG_TESTS",
    "[integration-test](thorg://notes/v39ros7fs0llk7r17iss4xt)",
  )
}

/**
 * [ASGARD_IS_RUNNING_AS_SINGLE_TEST](thorg://notes/7yczws2fqj9noc1sht8mflr)
 * */
@AnchorPoint("anchor_point.Mekn5KLjNGgIzj5tFEYOac7B.E")
fun isRunningAsSingleTest(): Boolean =
  isIntegLikeEnvVariableEnabled(
    "ASGARD_IS_RUNNING_AS_SINGLE_TEST",
    "[integration-test](thorg://notes/v39ros7fs0llk7r17iss4xt)",
  )

fun isLoadTestEnabled(): Boolean =
  isIntegLikeEnvVariableEnabled(
    "ASGARD_RUN_LOAD_INTEG_TESTS",
    "[ASGARD_RUN_LOAD_INTEG_TESTS](thorg://notes/33ft1yd8zqdit7u18w1nw3m)",
  )

@AnchorPoint("anchor_point.9F5NaW87B1iSQa2eioZaVIDX")
fun isPercentileLoadTestEnabled(): Boolean =
  isIntegLikeEnvVariableEnabled(
    "ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS",
    "[ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS](thorg://notes/1pjutwbhgszphxgnkxjisv7)",
  )

@AnchorPoint("anchor_point.KO0JpGvqbapMhrapat10BrJU")
fun isEnduranceTestEnabled(): Boolean =
  isIntegLikeEnvVariableEnabled(
    "ASGARD_RUN_ENDURANCE_TESTS",
    "[ASGARD_RUN_ENDURANCE_TESTS](thorg://notes/0o27iktwc691dkp5kcmoz8c)",
  )

/**
 * [local-git-server-integ-test](thorg://notes/8108ajm10xtprarqnf5b21m)
 * */
// [local-git-server-integ-test](thorg://notes/8108ajm10xtprarqnf5b21m)
fun isLocalGitServerIntegTestEnabled(): Boolean {
  val areEnabled =
    isIntegLikeEnvVariableEnabled(
      "ASGARD_RUN_LOCAL_GIT_SERVER_INTEG_TESTS",
      "[local-git-server-integ-test](thorg://notes/8108ajm10xtprarqnf5b21m)",
    )

  // If these tests are enabled let's make sure the SSH local server is running.
  // And is configured as expected.
  // So that there is clear failure message with instructions if it's not running.
  // Rather than some cryptic message down the road.
  if (areEnabled) {
    runBlocking {
      SSHServerValidator.validateOrThrow()
    }
  }

  return areEnabled
}

/**
 * [ASGARD_FORCE_EXTENDED_INTEG_TESTS_IN_INTELLIJ](thorg://notes/pfndrn6z632tuo45fbh3fja)/ap.pfndrn6z63 */
private val shouldForceEnableIfUnderIntellij =
  envBooleanDefaultFalse("ASGARD_FORCE_EXTENDED_INTEG_TESTS_IN_INTELLIJ")

private fun isIntegLikeEnvVariableEnabled(
  envVariableName: String,
  relatedNoteMDLink: String,
): Boolean {
  if (shouldForceEnableIfUnderIntellij && TestEnvUtil.isRunningInIntelliJ) {
    return true
  }

  return isIntegLikeEnvVariableEnabledRawImpl(envVariableName, relatedNoteMDLink)
}

private fun isIntegLikeEnvVariableEnabledRawImpl(
  envVariableName: String,
  relatedNoteMDLink: String,
): Boolean {
  val envVar = system().getEnvVariable(envVariableName)
  val isEnabled = envVar != null && envVar == "true"
  if (!isEnabled) {
    consoleOut().printlnColored(
      message = "Skipping integ-like tests as [$envVariableName] env variable is not set to \"true\" (note: needs to be set to a string value of \"true\"). Related note: $relatedNoteMDLink",
      color = ConsoleColor.YELLOW,
    )
  }
  return isEnabled
}
