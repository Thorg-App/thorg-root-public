package com.asgard.testTools

import com.asgard.AsgardConstants
import com.asgard.core.util.envBooleanDefaultFalse

/**
 * During typical build this will be false.
 *
 * Set [[AsgardConstants.EnvironmentVariables.ASGARD_REGENERATE_TEST_DATA]] to true to
 * allow regeneration of test data.
 *
 * This is useful when we need to perform some test data generation that is too expensive
 * to perform on every test and is stable enough that is once it is performed, the
 * data that is generated from it can be used in a unit test.
 *  */
fun shouldRegenerateTestData() =
  envBooleanDefaultFalse(
    AsgardConstants.EnvironmentVariables.ASGARD_REGENERATE_TEST_DATA,
  )
