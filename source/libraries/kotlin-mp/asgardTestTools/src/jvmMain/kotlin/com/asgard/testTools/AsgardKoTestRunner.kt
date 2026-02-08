package com.asgard.testTools

import com.github.ajalt.mordant.TermColors
import io.kotest.common.KotestInternal
import io.kotest.core.spec.Spec
import io.kotest.engine.TestEngineLauncher
import io.kotest.engine.listener.EnhancedConsoleTestEngineListener
import kotlin.reflect.KClass

/**
 * Utility to create a temporary main function for a test that you are working on to
 * have initialization be cut down by 3-4x times experimentally.
 *
 * Example usage:
 * ```kotlin
 * fun main(args: Array<String>) {
 *     AsgardKoTestRunner.run(InitTimingTest::class)
 * }
 *
 * class InitTimingTest : DescribeSpec({
 *     describe("hi1") {
 *         it("hi2") {
 *             println("hi-5:25")
 *         }
 *     }
 * })
 * ```
 *
 * Known issue:
 * /** [Cannot Run Kotlin Main Method in Android Project](thorg://notes/nslcnz9nmyi5esk8a1c0a1f/) */
 * */
class AsgardKoTestRunner {
  companion object {
    @OptIn(KotestInternal::class)
    fun run(kClass: KClass<out Spec>) {
      val listener = EnhancedConsoleTestEngineListener(TermColors(level = TermColors.Level.ANSI256))

      TestEngineLauncher(listener)
        .withClasses(kClass)
        .launch()
    }
  }
}
