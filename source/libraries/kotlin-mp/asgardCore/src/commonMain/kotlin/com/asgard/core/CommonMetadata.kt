@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core

import kotlin.time.Clock

class CommonMetadata {
  companion object {
    /** Stamp which would get recorded on the first time its accessed
     * and will stay the same way throughout the app.  */
    val appStartTime = Clock.System.now()
    val appStartTimeMillis = appStartTime.toEpochMilliseconds()
  }
}

class CommonMetadataMockable {
  val appStartTimeMillis by lazy {
    CommonMetadata.appStartTimeMillis
  }
}
