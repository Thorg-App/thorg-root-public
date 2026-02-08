import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Type-safe extension for JavaScript base plugin configuration.
 *
 * Provides helper functions for derived plugins to configure JavaScript targets.
 * This replaces the previous unsafe ext property approach with proper Gradle Extension API.
 *
 * Usage in derived plugins:
 * ```kotlin
 * val jsBase = extensions.getByType<JsBasePluginExtension>()
 * jsBase.configureJsSourceSets()
 * jsBase.disableYarnLock()
 * ```
 *
 * @AnchorPoint("anchor_point.JS_BASE_PLUGIN_EXTENSION")
 */
abstract class JsBasePluginExtension(
  private val project: Project,
) {
  private var sourceSetConfigured = false

  /**
   * Configure JavaScript source sets with common dependencies and settings.
   *
   * This function uses `afterEvaluate` to ensure it runs after the JS target is fully
   * configured in derived plugins. This prevents cryptic runtime errors that can occur
   * if source sets are accessed before the target configuration is complete.
   *
   * Safe to call at any point in derived plugins - configuration will be deferred until
   * the project is fully evaluated.
   *
   * This function is idempotent - calling it multiple times will throw an error to prevent
   * registering duplicate afterEvaluate blocks.
   */
  fun configureJsSourceSets() {
    if (sourceSetConfigured) {
      error(
        """
        configureJsSourceSets() has already been called for project '${project.name}'.
        This method should only be called once per project to avoid registering duplicate
        afterEvaluate blocks. Check your plugin configuration to ensure this method is
        not called multiple times.
        """.trimIndent(),
      )
    }
    sourceSetConfigured = true

    project.afterEvaluate {
      val kotlin = project.extensions.getByType(KotlinMultiplatformExtension::class.java)

      // Configure jsMain source set with validation
      val jsMain =
        kotlin.sourceSets.findByName("jsMain")
          ?: error(
            """
            JS target not configured. The jsBase.configureJsSourceSets() method requires
            a JS target to be configured. Make sure your plugin configures kotlin.js { ... }
            before calling this method.
            """.trimIndent(),
          )

      // Enable @JsExport annotation support automatically (for @OmniExport which uses @JsExport internally)
      jsMain.languageSettings.optIn("kotlin.js.ExperimentalJsExport")

      // jsTest doesn't need special configuration as Kotest is inherited from commonTest
    }
  }

  /**
   * Disable yarn lock file validation since we don't commit yarn.lock for libraries.
   * This prevents build failures in CI when the lock file is generated/modified.
   *
   * @AnchorPoint("anchor_point.Ei1Sc9oaCZyZayRRJpMtXVYR")
   */
  fun disableYarnLock() {
    project.tasks.withType(org.jetbrains.kotlin.gradle.targets.js.yarn.YarnLockStoreTask::class.java) {
      enabled = false
    }
  }
}
