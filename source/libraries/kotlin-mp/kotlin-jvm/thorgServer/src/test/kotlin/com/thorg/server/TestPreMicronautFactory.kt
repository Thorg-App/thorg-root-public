// Put this in: src/test/kotlin/thorgServer/TestBeanFactory.kt (adjust package if needed)
package com.thorg.server // Or your actual test package structure

import com.asgard.core.out.LogLevel
import com.asgard.core.util.time.MainStartTimeMark
import com.thorg.core.data.config.backendConfig.ThorgBackendConfig
import com.thorg.core.data.config.backendConfig.section.AdvancedConfig
import com.thorg.core.data.config.backendConfig.section.StartupConfig
import com.thorg.core.data.config.backendConfig.section.VisitConfig
import com.thorg.core.data.environment.directories.DirectoryWorkspace // Import your actual class
import com.thorg.server.setup.startup.factory.nonMicronaut.PreMicronautFactory
import com.thorg.server.setup.startup.factory.nonMicronaut.PreMicronautStartupData
import com.thorg.test.integsetup.TestWorkspaceCreator
import com.thorg.testsetup.data.Copied
import io.kotest.common.runBlocking // Or use kotlinx.coroutines.runBlocking
import io.micronaut.context.annotation.Factory
import jakarta.inject.Singleton // Use jakarta.inject.Singleton

data class MicronautTestWorkspace(
  val copied: Copied,
  val workspace: DirectoryWorkspace,
)

@Factory
class TestWorkspaceFactory {
  @Singleton
  fun micronautTestWorkspace(): MicronautTestWorkspace =
    runBlocking {
      println("[DEBUG TestPreMicronautFactory] Creating MicronautTestWorkspace instance for test.")

      val testWorkspace =
        TestWorkspaceCreator.instance().createNewWorkspaceWith1VaultPopulated(
          "thorgServer",
          ThorgServerTestConstants.HOW_MANY_NOTES_IN_DEFAULT_SETUP,
        )

      MicronautTestWorkspace(
        copied = testWorkspace.copied,
        workspace = testWorkspace.workspace,
      )
    }
}

@Factory
class TestStartupDataFactory(
  private val micronautTestWorkspace: MicronautTestWorkspace,
) {
  @Singleton
  fun createStartupData(): PreMicronautStartupData {
    // We perform the pre-computation once when the factory is created.
    // NOTE: Using runBlocking here is generally acceptable for test setup,
    // but be aware it blocks the thread. If PreMicronautFactory is very heavy,
    // it might slow down test initialization.
    return runBlocking {
      println("[DEBUG TestPreMicronautFactory] Executing PreMicronautFactory.standard().getStartupData() for test...")

      val thorgBackendConfig =
        ThorgBackendConfig(
          startup =
            StartupConfig(
              workspacePath = micronautTestWorkspace.workspace.path.absoluteNormalizedPathStr,
              thorgUsername = "test-user",
              machineName = "test-machine",
              // Tests need to wait for initialization (search index ready) before running assertions.
              waitForInitialization = true,
            ),
          visit =
            VisitConfig(
              minVisitationTimeMillis = 3000,
              autoUnfocusTtlMillis = 180_000,
            ),
          advancedConfig =
            AdvancedConfig(
              logLevel = LogLevel.INFO,
            ),
        )

      PreMicronautFactory.standard().getStartupData(
        arrayOf(
          "--config-json",
          thorgBackendConfig.toJson(),
        ),
        MainStartTimeMark.standard(),
      )
    }
  }
}
