package com.thorg.core.util.dev

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.serialization.AsgardDebugStateDumpable
import com.thorg.core.serialization.JsonUtil
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@ThreadSafe("using mutex to protect access to map.")
@Serializable
class DebugDumpableCollector : AsgardDebugStateDumpable {
  private val mutableMap = mutableMapOf<String, String>()

  @Transient
  private val mutex = Mutex()

  suspend fun add(
    name: String,
    state: AsgardDebugStateDumpable,
  ) {
    mutex.withLock {
      mutableMap.put(name, state.dumpDebugStateAsJson())
    }
  }

  override suspend fun dumpDebugStateAsJson(): String =
    mutex.withLock {
      JsonUtil.toJson(serializer(), this)
    }
}
