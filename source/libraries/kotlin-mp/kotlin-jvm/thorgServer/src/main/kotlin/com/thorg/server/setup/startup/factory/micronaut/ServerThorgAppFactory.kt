package com.thorg.server.setup.startup.factory.micronaut

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.core.file.watcher.FileWatcherFactory
import com.asgard.core.file.watcher.RealFileWatcherFactory
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.util.time.RealTimeProvider
import com.asgardjvm.core.AsgardJson
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.config.MarkdownEditorConfig
import com.thorg.core.kernel.lifecycle.init.ThorgKernelBuilder
import com.thorg.core.orchestration.events.EventListenerImpl
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.server.setup.startup.factory.nonMicronaut.PreMicronautStartupData
import io.micronaut.context.annotation.Context
import io.micronaut.context.annotation.Factory
import jakarta.inject.Singleton
import kotlinx.coroutines.runBlocking

@Factory
class OutServerFactory(
  @Suppress("MnInjectionPoints") private val startupData: PreMicronautStartupData,
) {
  @Singleton
  fun outFactory(): OutFactory = startupData.outFactory
}

@AnchorPoint("anchor_point.rSdNAE971dMjGo1do375EY6d")
@Factory
class ServerThorgKernelFactory(
  @Suppress("MnInjectionPoints") private val startupData: PreMicronautStartupData,
) {
  private val out: Out = startupData.outFactory.getOutForClass(ServerThorgKernelFactory::class)

  /**
   * Class created so we can assign Out with a class that makes more sense
   * when listening to all events.
   *  */
  class ThorgServerListenerToAllEvents(
    outFactory: OutFactory,
  ) {
    val out = outFactory.getOutForClass(ThorgServerListenerToAllEvents::class)

    suspend fun registerToListenToAllEvents(kernel: ThorgKernel) {
      kernel.registerEventListener(
        EventListenerImpl(
          eventHandler = { rawEvent ->
            out.info(
              "received_event",
              Val(AsgardJson.toJson(rawEvent), ValType.SERIALIZED_EVENT),
            )
          },
          eventTypes = setOf(EventType.All),
          sourceComponentName = "ThorgServerListenerToAllEvents",
        ),
      )
    }
  }

  /**
   * Annotations:
   * @Singleton: [[...micronaut.ref.factory-singletons-are-respected]]/p4lxpx76mzp2fhbu7vpoud3
   * @Context: Get this bean to start initialization on server startup.
   *  */
  @AnchorPoint("anchor_point.0vOe2jfaYmutbUypSEk2kykm")
  @Context
  @Singleton
  fun getThorgKernel(): ThorgKernel {
    return runBlocking {
      out.info("Creating ThorgKernel")

      // Select file watcher factory based on dev options configuration
      val fileWatcherFactory: FileWatcherFactory =
        if (startupData.thorgBackendConfig.devOptions.disableFileWatcher) {
          out.infoHighlight("file_watcher_disabled_via_dev_options")
          FakeFileWatcherFactory()
        } else {
          RealFileWatcherFactory()
        }

      val thorgKernelFactory =
        ThorgKernelBuilder(
          startupData.directoryWorkspace,
          startupData.thorgUsername,
          startupData.machineName,
          startupData.mainStartTimeMark,
          thorgConfigManager = startupData.thorgConfigManager,
          outFactory = startupData.outFactory,
          appRuntime = startupData.appRuntime,
          homeThorgDirectory = startupData.homeThorgDirectory,
          topCoroutineScope = startupData.topCoroutineScope,
          eventSystem = startupData.eventSystem,
          timeProvider = RealTimeProvider(),
          fileWatcherFactory = fileWatcherFactory,
          dispatcherProvider = startupData.dispatcherProvider,
          visitationHistoryConfig =
            VisitationHistoryConfigImpl(
              minVisitationMillis = startupData.thorgBackendConfig.visit.minVisitationTimeMillis,
              autoUnfocusTtlMillis = startupData.thorgBackendConfig.visit.autoUnfocusTtlMillis,
            ),
          // By default, don't wait for initialization (Lucene indexing) before completing wire-up.
          // Port file will be written as soon as Micronaut is ready.
          // Client uses PingController to check if server has achieved desired state.
          // Tests can set waitForInitialization=true to wait for initialization before running assertions.
          waitForInitialization = startupData.thorgBackendConfig.startup.waitForInitialization,
          singleProcessPerWorkspaceVerifier = startupData.singleProcessPerWorkspaceVerifier,
          // Default config: do NOT emit events from WebviewEditor to NativeEditor
          // (VSCode file-watching handles native editor refresh automatically)
          markdownEditorConfig = MarkdownEditorConfig(),
        )

      val kernel =
        thorgKernelFactory
          .build()

      return@runBlocking kernel
    }
  }
}
