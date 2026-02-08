@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.testsetup

import com.asgard.test.mock.Mocker
import kotlin.time.Clock
import kotlin.time.Instant

class ClockMocker {
  companion object {
    fun mockClock(timestamp: String = "1970-01-01T00:00:00Z"): Clock {
      val mockClock = Mocker.mock<Clock>()
      Mocker.every { mockClock.now() } returns Instant.parse(timestamp)
      return mockClock
    }
  }
}
