package com.thorg.core.testutil

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.file.Directory
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.for_tests.testout.TestOutManagerStatic
import com.asgard.core.platform.AppRuntime
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.core.threading.scope.TopCoroutineScope
import com.asgard.core.util.time.RealTimeProvider
import com.asgard.core.util.time.TimeProvider
import com.asgard.gitDrivenTest.GitDrivenTester
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.impl.VaultImpl
import com.thorg.core.orchestration.events.impl.EventSystemImpl
import com.thorg.core.util.NoteIdGenerator
import com.thorg.core.util.impl.NoteIDGeneratorImpl

/** Test Factory.
 *
 *  For centralizing creation of commonly used classes so that their constructors
 *  aren't spread out.
 *  */
class TF {
  companion object {
    /**
     * Creates a vault for testing purposes.
     * Note: This creates a simple VaultImpl without registry tracking.
     */
    fun createVaultForTest(directory: Directory, outFactory: OutFactory): Vault = VaultImpl(directory, outFactory)

    val outFactory = TestOutManagerStatic.testOutFactory

    val scope = TopCoroutineScope.default(dispatcherProvider(AppRuntime.JVM_NON_MOBILE), outFactory)
    val realTimeProvider: TimeProvider = RealTimeProvider()

    val noteIdGenerator: NoteIdGenerator = NoteIDGeneratorImpl()

    val eventSystem = EventSystemImpl(outFactory, scope)
    val yamlMapper = yamlMapper()

    suspend fun gitDrivenTester(additionalTestFolderPrefix: String): GitDrivenTester =
      com.asgard.gitDrivenTest.gitDrivenTester(
        outFactory,
        reuseCopiedRepo = false,
        additionalTestFolderPrefix = additionalTestFolderPrefix,
      )
  }
}
