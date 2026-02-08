package com.asgard.testTools.extensionMethods

import com.asgard.core.threading.awaitable.Awaitable
import kotlin.time.Duration.Companion.milliseconds

suspend fun Awaitable.awaitQuick() {
  this.await(1003.milliseconds)
}
