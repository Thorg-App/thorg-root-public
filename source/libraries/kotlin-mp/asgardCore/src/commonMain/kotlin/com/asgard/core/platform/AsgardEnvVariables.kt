package com.asgard.core.platform

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.util.envBooleanDefaultFalse

/** Class to wrap env variables usages. */
class AsgardEnvVariables {
  companion object {
    /**
     * [ASGARD_EXCLUDE_SLOWER_RUNNING_TESTS](thorg://notes/1qfr40tk14tnnmtpswrkym2)
     * */
    @AnchorPoint("anchor_point.PZobbaIZfS3rZISQpOmfrriU")
    fun shouldExcludeSlowRunningTests() = envBooleanDefaultFalse("ASGARD_EXCLUDE_SLOWER_RUNNING_TESTS")
  }
}
