/**
 * [buildlogic.kotlin-multiplatform-js-base.gradle.kts]
 *
 * Base configuration plugin for Kotlin Multiplatform libraries with JavaScript target.
 *
 * This plugin provides common JavaScript configuration shared by both:
 * - buildlogic.kotlin-multiplatform-with-shared-js (Browser + Node.js)
 * - buildlogic.kotlin-multiplatform-with-node-js (Node.js only)
 *
 * DO NOT apply this plugin directly. Use one of the specialized plugins above.
 *
 * Common features:
 * - TypeScript definition generation for @JsExport declarations
 * - Kotest test framework support with KSP
 * - Standard jsMain/jsTest source sets
 * - @JsExport experimental API opt-in
 * - Yarn lock file validation disabled
 *
 * @AnchorPoint("anchor_point.NEW_BASE_JS_PLUGIN")
 */
plugins {
    id("buildlogic.kotlin-multiplatform")
    id("io.kotest.multiplatform")

    // KSP is required for Kotest on non-JVM platforms (JS, Native, Wasm)
    // Kotest uses KSP for compile-time code generation to work around
    // the lack of runtime annotation support on these platforms
    id("com.google.devtools.ksp")
}

// Register type-safe extension for derived plugins
// Extension class is defined in JsBasePluginExtension.kt
extensions.create("jsBase", JsBasePluginExtension::class.java, project)
