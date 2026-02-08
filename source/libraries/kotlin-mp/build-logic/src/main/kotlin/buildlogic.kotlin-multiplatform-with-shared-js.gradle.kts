/**
 * [buildlogic.kotlin-multiplatform-with-shared-js.gradle.kts](thorg://notes/nutaeh9gkw7q6uwpc7tdyh0)
 *
 * Convention plugin for Kotlin Multiplatform libraries targeting Browser & Node.js environments.
 * Extends buildlogic.kotlin-multiplatform-js-base to add both Node.js and browser targets.
 *
 * Use this plugin for libraries that need to run in browser environments (e.g., VSCode
 * extension UI, web applications) where code must work in both Node.js and browser.
 *
 * Targets: JVM + JS (Node.js + Browser)
 *
 * Usage:
 * ```kotlin
 * plugins {
 *     id("buildlogic.kotlin-multiplatform-with-shared-js")
 * }
 * ```
 *
 * Features:
 * - All base JavaScript configuration from buildlogic.kotlin-multiplatform-js-base
 * - Node.js target with Mocha test runner (10s timeout)
 * - Browser target with executable binaries and Karma/Chrome Headless tests
 * - Webpack dev server at :8081
 * - TypeScript definitions for browser consumption
 *
 * Current Users:
 * - asgardCoreShared
 * - thorgCoreShared
 *
 * Note: Only use this plugin for libraries with JS-compatible dependencies.
 * Libraries with JVM-only dependencies (e.g., JGit, Lucene) should use the base
 * buildlogic.kotlin-multiplatform plugin instead.
 *
 * Dependency Management:
 * - asgardTestTools is JVM-only and is NOT added to JS targets
 *   (base plugin adds it only to jvmTest, not commonTest)
 * - asgardBuildConfig supports all targets including JS, available in commonMain
 *
 * TypeScript Definitions:
 * - Generated automatically at: build/js/packages/<projectName>/kotlin/<projectName>.d.ts
 *  - Where <projectName> is ThorgKotlinMP-<moduleName>
 *      - Example: [ThorgKotlinMP-asgardCoreShared]
 * - Only declarations marked with @OmniExport (or @JsExport) are included in TypeScript definitions
 * - Use @JsName to control exported function names
 * - Note: @OmniExport is the preferred annotation that works in commonMain
 *
 * @AnchorPoint("anchor_point.Zy9xsSUE8ih3OM6cuvvtrYlE")
 */

plugins {
    id("buildlogic.kotlin-multiplatform-js-base")
}

kotlin {
    js {
        // Node.js environment for testing library code
        // Provides access to file system and Node.js APIs needed for library tests
        nodejs {
            testTask {
                useMocha {
                    timeout = "10000"  // 10 second timeout for tests
                }
            }
        }

        // Browser environment for executable binaries and TypeScript definitions
        browser {
            binaries.executable()

            testTask {
                useKarma {
                    // Use Chrome (not Chromium) - Chrome is commonly installed on Windows
                    // ChromeHeadless uses CHROME_BIN env var
                    useChromeHeadless()
                    // Additional flags for containerized/sandboxed environments
                    // (--no-sandbox, --disable-dev-shm-usage, etc.)
                    useConfigDirectory(project.rootProject.projectDir.resolve("karma.config.d"))
                }
            }
        }

        // Enable TypeScript definition generation for all JS-enabled libraries
        generateTypeScriptDefinitions()
    }
}

// Configure source sets after JS target is configured using type-safe extension
val jsBase = extensions.getByType<JsBasePluginExtension>()
jsBase.configureJsSourceSets()
jsBase.disableYarnLock()
