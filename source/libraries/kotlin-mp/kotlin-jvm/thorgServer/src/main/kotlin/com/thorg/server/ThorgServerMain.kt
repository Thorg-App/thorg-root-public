package com.thorg.server

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.util.time.MainStartTimeMark
import com.thorg.server.setup.exceptionHandler.GlobalExceptionHandler
import com.thorg.server.setup.shutdown.ShutdownCleanupListener
import com.thorg.server.setup.startup.factory.micronaut.ServerThorgKernelFactory
import com.thorg.server.setup.startup.factory.nonMicronaut.PreMicronautFactory
import com.thorg.server.setup.startup.factory.nonMicronaut.PreMicronautStartupData
import com.thorg.server.setup.startup.micronautOverride.CustomMicronaut
import io.kotest.common.runBlocking
import kotlinx.coroutines.CancellationException
import kotlin.time.Duration

/**
 * [ThorgServerMain](thorg://notes/16d6noy3fzip81a423yqxuc)
 *
 * Main entry point of Thorg Server.
 *
 * Micronaut is going to perform the wire up.
 *
 * The following annotation is are of most importance:
 * - Controller: classes that power REST API endpoints.
 * - Factory: Classes that provide implementations to controllers.
 *
 * ## Classes to highlight:
 * - [ServerThorgKernelFactory]: Highlighted Micronaut Factory class provides ThorgKernel instance.
 * - [ShutdownCleanupListener]: Performs shutdown/clean up.
 * - [GlobalExceptionHandler]: Handles unhandled exceptions from controllers.
 *
 * ## Running in IDE
 * [running ThorgServerMain Locally (separate from VSCode)](thorg://notes/2xpo8hx1olr750ipyw6isst)
 * */
@AnchorPoint("anchor_point.HlheOvKo1Ng8qXH3MQlraCsK")
class ThorgServerMain {
  companion object {
    @Throws(Exception::class)
    @JvmStatic
    fun main(args: Array<String>) {
      val mainStartTimeMark = MainStartTimeMark.standard()

      val startupData: PreMicronautStartupData =
        runBlocking {
          PreMicronautFactory.standard().getStartupData(args, mainStartTimeMark)
        }
      verifyEligibilityForStarting(startupData)

      val outUtil = ThorgServerMainOutUtil.from(startupData)
      try {
        CustomMicronaut
          .build(*args)
          // It's good practice to specify the main class for the builder
          .mainClass(ThorgServerMain::class.java)
          // --- Register the pre-created instance ---
          // This happens BEFORE context starts scanning classes.
          .singletons(startupData)
          // --- Start the context ---
          // This triggers scanning, finds ConsumerBean, and injects myEarlyBeanInstance.
          .start()
          // --- Manage context lifecycle ---
          // 'use' ensures context.close() is called on shutdown (e.g., Ctrl+C)
          .use { applicationContext ->
            // For server applications, block the main thread to keep running.
            // Wait for shutdown completion via CountDownLatch instead of Thread.join()
            runBlocking {
              startupData.shutdownLatch.await(Duration.INFINITE)

              // Using println as we don't know whether out will have time to flush its buffers now
              // as the shutdown latch has been counted down.
              println("Shutdown latch has been counted down, we are not awaiting on it in main thread.")
            }
          }
      } catch (exc: InterruptedException) {
        Thread.currentThread().interrupt() // Handle interruption gracefully

        outUtil.outInterrupted(exc)
      } catch (exc: CancellationException) {
        throw exc
      } catch (exc: Exception) {
        outUtil.outErrorOccurredFromServerStart(exc)
      }

      runBlocking {
        startupData.close()
      }

      // Here we avoid any forceful exitProcess, and allow the main thread to exit.
      // Given that we shouldn't have any non-daemon threads left, this will exit the process.
    }

    private fun verifyEligibilityForStarting(startupData: PreMicronautStartupData) {
      val startupEligibilityChecker = startupData.startupEligibilityChecker

      if (!startupEligibilityChecker.isNoOp) {
        runBlocking {
          // For now will throw exception when it fails; once we have plugin starting
          // the server we will want to make sure this still makes sense and display this
          // nicely to the user, potentially refactoring exception to something else or
          // catching it for special processing.
          // [Make Sure Startup Eligibility Exception Are Handled Gracefully by Plugin](thorg://notes/u68oo9g7tnntyu27ielzlng)
          // @AnchorPoint("anchor_point.r9YyXSmb0dYLKk9YReOIwi4n")
          startupEligibilityChecker.performStartupCheck()
        }
      }
    }
  }
}
