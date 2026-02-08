package com.asgard.core.out

import com.asgard.core.annotation.ThreadSafe
import kotlinx.serialization.Serializable

@ThreadSafe
interface ThreadInfoProvider {
  fun getThreadInfo(): ThreadInfo?
}

@Serializable
data class ThreadInfo(
  val name: String,
  val id: Long,
) {
  override fun toString(): String = "tid:$id/$name"

  companion object {
    fun clientOriginatedThreadInfoPlaceholder(): ThreadInfo = ThreadInfo("client-process", 0L)
  }
}

expect fun threadInfoProvider(): ThreadInfoProvider
