package com.thorg.core.data.config.backendConfig

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.serialization.ValConvertible
import com.thorg.core.data.config.backendConfig.section.AdvancedConfig
import com.thorg.core.data.config.backendConfig.section.DevOptionsConfig
import com.thorg.core.data.config.backendConfig.section.StartupConfig
import com.thorg.core.data.config.backendConfig.section.VisitConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * [ThorgBackendConfig](thorg://notes/u45s77uohtumkv35k7wry1j)
 *
 * JSON configuration format that contains all server configuration options.
 * This can be provided either inline via --config-json or via file path using --config-file.
 *
 * ### In the future
 * We can add ThorgBackendConfigProvider that keeps an instance of this configuration
 * and expose a controller which will allow modification of some of at least some
 * of these values without requiring a server restart.
 */
@AnchorPoint("anchor_point.xW10wVXYCEj687uA0N8VT2bL")
@Serializable
data class ThorgBackendConfig(
  val startup: StartupConfig,
  val visit: VisitConfig,
  val devOptions: DevOptionsConfig = DevOptionsConfig(),
  val advancedConfig: AdvancedConfig,
) : AsgardSerializable,
  ValConvertible {
  override fun toJson(): String = kotlinxJson.encodeToString(this)

  private fun validateSanityCheck() {
    this.startup.validateSanityCheck()
    this.visit.validateSanityCheck()
  }

  override fun toVal(): Val = Val(this, ValType.THORG_BACKEND_CONFIG)

  companion object {
    private val kotlinxJson =
      Json {
        ignoreUnknownKeys = false
        isLenient = false
      }

    fun fromJson(json: String): ThorgBackendConfig {
      try {
        val thorgBackendConfig = kotlinxJson.decodeFromString<ThorgBackendConfig>(json)

        thorgBackendConfig.validateSanityCheck()

        return thorgBackendConfig
      } catch (e: Exception) {
        throw IllegalArgumentException(
          "Couldn't parse json configuration. IF you are developer of thorg and run into this. Look at [THORG_SERVER_DEV_CONFIG_FILE](thorg://notes/cd8oejuuqgxgmz1vp1hlj8d) note it should lead you to a file that contains valid configuration format.",
          e,
        )
      }
    }
  }
}