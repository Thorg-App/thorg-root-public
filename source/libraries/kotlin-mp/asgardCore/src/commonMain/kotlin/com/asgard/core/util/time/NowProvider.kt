package com.asgard.core.util.time

/**
 * Simple [currentMillis] provider that makes it easy to swap in a [FakeNowProvider]
 * in unit tests. */
interface NowProvider {
  fun currentMillis(): Long

  companion object {
    fun default(): NowProvider = RealNowProvider
  }
}

object RealNowProvider : NowProvider {
  override fun currentMillis(): Long =
    com.asgard.core.util.time
      .currentMillis()
}

class FakeNowProvider : NowProvider {
  private var fakeCurrentMillis: Long = 0L

  override fun currentMillis(): Long = fakeCurrentMillis

  fun setCurrentMillis(millis: Long) {
    fakeCurrentMillis = millis
  }

  fun advanceMillis(millis: Long) {
    fakeCurrentMillis += millis
  }
}
