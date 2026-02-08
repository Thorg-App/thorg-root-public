package com.asgard.core.shared

import com.asgard.AsgardEnvironment

/**
 * Simple validation helper to verify that commonMain code is accessible from JavaScript target.
 *
 * This object demonstrates that:
 * 1. Common code compiles to JavaScript
 * 2. JS code can call into common code
 * 3. The multiplatform setup is working correctly
 * 4. asgardBuildConfig is accessible from commonMain (and thus from all targets including JS)
 *
 * Usage in browser:
 * - Run: ./gradlew asgardCoreShared:jsBrowserDevelopmentRun
 * - Open: http://localhost:8080
 * - Verify: Message appears in browser and console
 */
object JsValidationHelper {
  fun getValidationMessage(): String {
    val buildType = AsgardEnvironment.buildType.name
    return "✓ CommonMain code is accessible from JS! asgardCoreShared is working. BuildType=$buildType"
  }
}
