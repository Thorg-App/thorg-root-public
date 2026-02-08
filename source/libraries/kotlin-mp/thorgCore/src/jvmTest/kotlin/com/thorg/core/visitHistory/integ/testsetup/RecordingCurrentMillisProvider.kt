package com.thorg.core.visitHistory.integ.testsetup

import com.asgard.core.util.time.currentMillis

class RecordingCurrentMillisProvider {
  val recordedMillis = mutableListOf<Long>()

  fun getCurrentMillisAndRecord(): Long {
    val currentMillis = currentMillis()

    recordedMillis.add(currentMillis)

    return currentMillis
  }
}
