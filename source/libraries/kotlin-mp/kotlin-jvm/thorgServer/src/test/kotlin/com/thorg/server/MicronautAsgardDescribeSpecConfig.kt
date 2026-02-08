package com.thorg.server

import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig

/**
 * Configuration for [MicronautAsgardDescribeSpec].
 *
 * @param asgardDescribeSpecConfig Configuration for the parent [com.asgard.testTools.describe_spec.AsgardDescribeSpec].
 */
data class MicronautAsgardDescribeSpecConfig(
  val asgardDescribeSpecConfig: AsgardDescribeSpecConfig = AsgardDescribeSpecConfig.FOR_INTEG_TEST,
) {
  companion object {
    val FOR_INTEG_TEST =
      MicronautAsgardDescribeSpecConfig(
        asgardDescribeSpecConfig = AsgardDescribeSpecConfig.FOR_INTEG_TEST,
      )
  }
}
