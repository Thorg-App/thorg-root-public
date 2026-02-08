package com.asgard.testTools.platform

import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.serialization.kotlinxJsonSerializer
import kotlinx.serialization.Serializable

@Serializable
data class RuntimeInfo(
  val javaHeapSpaceMB: Long,
  val javaHeapUsedMB: Long,
  val javaHeapFreeMB: Long,
  val availableProcessors: Int,
  val totalMemoryMB: Long,
  val freeMemoryMB: Long,
  val javaVersion: String,
  val osName: String,
  val osVersion: String,
  val osArch: String,
) : AsgardSerializable {
  override fun toJson(): String = kotlinxJsonSerializer.encodeToString(serializer(), this)

  companion object {
    fun current(): RuntimeInfo = RuntimeInfoUtil.getCurrentRuntimeInfo()
  }
}

private object RuntimeInfoUtil {
  fun getCurrentRuntimeInfo(): RuntimeInfo {
    val runtime = Runtime.getRuntime()
    val maxMemory = runtime.maxMemory()
    val totalMemory = runtime.totalMemory()
    val freeMemory = runtime.freeMemory()
    val usedMemory = totalMemory - freeMemory

    return RuntimeInfo(
      javaHeapSpaceMB = maxMemory / (1024 * 1024),
      javaHeapUsedMB = usedMemory / (1024 * 1024),
      javaHeapFreeMB = freeMemory / (1024 * 1024),
      availableProcessors = runtime.availableProcessors(),
      totalMemoryMB = totalMemory / (1024 * 1024),
      freeMemoryMB = freeMemory / (1024 * 1024),
      javaVersion = System.getProperty("java.version"),
      osName = System.getProperty("os.name"),
      osVersion = System.getProperty("os.version"),
      osArch = System.getProperty("os.arch"),
    )
  }
}
