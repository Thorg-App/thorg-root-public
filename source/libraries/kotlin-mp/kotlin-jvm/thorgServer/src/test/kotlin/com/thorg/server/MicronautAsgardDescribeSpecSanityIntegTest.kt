package com.thorg.server

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.impl.PidFileLockingVerifier
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.core.spec.Spec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.micronaut.http.HttpRequest

private var thorgKernelCached: ThorgKernel? = null

/**
 * Sanity test to verify [MicronautAsgardDescribeSpec] works correctly.
 *
 * Tests verify:
 * - Spec can start up and access Micronaut beans
 * - HTTP client can make requests to the embedded server
 * - ThorgKernel is accessible
 * - Test workspace is accessible
 * - Logging infrastructure works
 * - Cleanup happens properly
 */
@OptIn(ExperimentalKotest::class)
class MicronautAsgardDescribeSpecSanityIntegTest :
  MicronautAsgardDescribeSpec({

    describe("MicronautAsgardDescribeSpec sanity checks").config(enabledIf = { isIntegTestEnabled() }) {

      describe("GIVEN the spec has started up") {

        it("THEN applicationContext should be available") {
          applicationContext.shouldNotBeNull()
          applicationContext.isRunning shouldBe true
        }

        it("THEN embeddedServer should be started") {
          embeddedServer.shouldNotBeNull()
          embeddedServer.isRunning shouldBe true
          embeddedServer.port shouldNotBe 0
        }

        it("THEN httpClient should be available") {
          httpClient.shouldNotBeNull()
        }

        it("THEN thorgKernel should be available") {
          thorgKernel.shouldNotBeNull()

          thorgKernelCached = thorgKernel
        }

        it("THEN micronautTestWorkspace should be available") {
          micronautTestWorkspace.shouldNotBeNull()
          micronautTestWorkspace.workspace.shouldNotBeNull()
        }

        it("THEN appRuntime should be available") {
          appRuntime.shouldNotBeNull()
        }

        it("THEN outFactory should be available from AsgardDescribeSpec") {
          outFactory.shouldNotBeNull()
        }
      }

      describe("WHEN making HTTP requests") {

        it("THEN can call the ping endpoint") {
          val response =
            httpClient.toBlocking().retrieve(
              HttpRequest.GET<Any>("/ping"),
              String::class.java,
            )

          response shouldContain "status"
        }
      }

      describe("WHEN using test workspace") {

        it("THEN copied test data should be available") {
          val testNotes = micronautTestWorkspace.copied.searchTestNotes
          testNotes.shouldNotBeNull()
          testNotes.size shouldBe ThorgServerTestConstants.HOW_MANY_NOTES_IN_DEFAULT_SETUP
        }
      }

      describe("WHEN using logging from AsgardDescribeSpec") {

        it("THEN can log using outFactory") {
          val out = outFactory.getOutForClass(this::class)
          out.info("Test log message from spec")

          // If we got here without exception, logging worked
          true shouldBe true
        }
      }
    }
  }) {
  override suspend fun afterSpec(spec: Spec) {
    super.afterSpec(spec)

    withClue("We should have released the OS file upon closing as we are checking after the super.afterSpec(spec)") {
      val verifier = thorgKernelCached!!.internalObjects().singleProcessPerWorkspaceVerifier as PidFileLockingVerifier

      verifier.pidWritingProcessFileLock.isHeld.shouldBeFalse()
    }
  }
}
