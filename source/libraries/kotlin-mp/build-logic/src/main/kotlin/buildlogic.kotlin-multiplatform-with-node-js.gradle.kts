/**
 * [buildlogic.kotlin-multiplatform-with-node-js.gradle.kts](thorg://notes/mqm7r48i6nam04azg8w9lrr)
 *
 * Convention plugin for Kotlin Multiplatform libraries targeting Node.js environments only.
 * Extends buildlogic.kotlin-multiplatform-js-base to add Node.js target without browser support.
 *
 * Use this plugin for libraries that need Node.js APIs (file system, process, etc.) but
 * do NOT need to run in browser environments. This is suitable for:
 * - Server-side JavaScript utilities
 * - VSCode extension backend code (runs in Node.js)
 * - CLI tools compiled to JavaScript
 *
 * Targets: JVM + JS (Node.js only)
 *
 * Usage:
 * ```kotlin
 * plugins {
 *     id("buildlogic.kotlin-multiplatform-with-node-js")
 * }
 * ```
 *
 * Features:
 * - All base JavaScript configuration from buildlogic.kotlin-multiplatform-js-base
 * - Node.js target for both tests and binaries
 * - Mocha test runner (10s timeout)
 * - No browser/webpack configuration
 * - TypeScript definitions for Node.js consumption
 *
 * Difference from buildlogic.kotlin-multiplatform-with-shared-js:
 * - ❌ No browser target
 * - ❌ No webpack dev server
 * - ✅ Lighter build (no browser compilation)
 * - ✅ Full Node.js API access without browser compatibility concerns
 *
 * Note: Only use this plugin for libraries with JS-compatible dependencies.
 * Libraries with JVM-only dependencies (e.g., JGit, Lucene) should use the base
 * buildlogic.kotlin-multiplatform plugin instead.
 *
 * TypeScript Definitions:
 * - Generated automatically at: build/js/packages/<projectName>/kotlin/<projectName>.d.ts
 *  - Where <projectName> is ThorgKotlinMP-<moduleName>
 * - Only declarations marked with @OmniExport (or @JsExport) are included in TypeScript definitions
 * - Use @JsName to control exported function names
 * - Note: @OmniExport is the preferred annotation that works in commonMain
 *
 * @AnchorPoint("anchor_point.A7x7OzTJ5mKrFa0PGTxMeJ2v")
 */

plugins {
    id("buildlogic.kotlin-multiplatform-js-base")
}

kotlin {
    js {
        // Node.js environment for both testing and production binaries
        // Provides access to file system and Node.js APIs
        nodejs {
            testTask {
                useMocha {
                    timeout = "10000"  // 10 second timeout for tests
                }
            }

            // Enable executable binaries for Node.js
            binaries.executable()
        }

        // Enable TypeScript definition generation for Node.js consumption
        generateTypeScriptDefinitions()
    }
}

// Configure source sets after JS target is configured using type-safe extension
val jsBase = extensions.getByType<JsBasePluginExtension>()
jsBase.configureJsSourceSets()
jsBase.disableYarnLock()
