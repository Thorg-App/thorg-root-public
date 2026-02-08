package com.asgard.core.out.impl.for_tests.testout

import com.asgard.core.AsgardConstants
import com.asgard.core.data.value.Val
import com.asgard.core.out.LogLevel
import com.asgard.core.out.Out
import com.asgard.core.out.OutInput

class OutForTests(
  private val out: Out,
) : Out {
  override suspend fun log(outInput: OutInput) {
    out.log(outInput)
  }

  override suspend fun log(
    logLevel: LogLevel,
    message: String,
    vararg values: Val,
  ) {
    out.log(logLevel, message, *values)
  }

  override suspend fun log(
    logLevel: LogLevel,
    message: String,
    values: () -> List<Val>,
  ) {
    out.log(logLevel, message, values)
  }

  override suspend fun log(
    logLevel: LogLevel,
    message: String,
    valueProviders: Map<LogLevel, () -> List<Val>>,
  ) {
    out.log(logLevel, message, valueProviders)
  }

  suspend fun passedTest(testDescription: String) {
    this.info("${AsgardConstants.Emojis.GREEN_CHECKMARK} Passed Test: $testDescription")
  }
}

fun Out.toOutForTests(): OutForTests = OutForTests(this)
