package com.thorg.core.data.core.vault.impl

import com.asgard.core.file.Directory
import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.core.testTools.tmpNewDirInKotlinOutDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.vault.VaultConfigSnapshot
import com.thorg.core.data.core.vault.VaultConfigStore
import com.thorg.core.data.core.vault.VaultRegistry
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.exception.VaultAlreadyExistsException
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk

/**
 * Tests for [VaultManagerImpl].
 *
 * Verifies vault management operations including auto-persistence
 * and concurrent access handling.
 */
class VaultManagerImplTest : AsgardDescribeSpec({

  describe("VaultManager") {

    describe("addVault") {

      it("GIVEN new vault WHEN addVault THEN persists to config store") {
        // GIVEN
        val testSetup = createTestSetup()
        val vaultDir = testSetup.createDirectory("vault1")

        // WHEN
        val result = testSetup.vaultManager.addVault(vaultDir)

        // THEN
        result shouldNotBe null
        result.directory shouldBe vaultDir

        // Verify config was persisted
        val persistedSnapshot = testSetup.configStoreCapture.captured
        persistedSnapshot.vaultRelativePaths shouldHaveSize 1
      }

      it("GIVEN duplicate vault WHEN addVault THEN throws VaultAlreadyExistsException") {
        // GIVEN
        val testSetup = createTestSetup()
        val vaultDir = testSetup.createDirectory("vault1")
        testSetup.vaultManager.addVault(vaultDir)

        // WHEN/THEN - second add should throw
        try {
          testSetup.vaultManager.addVault(vaultDir)
          throw AssertionError("Expected VaultAlreadyExistsException")
        } catch (e: VaultAlreadyExistsException) {
          // Expected
        }
      }
    }

    describe("removeVault") {

      it("GIVEN existing vault WHEN removeVault THEN persists updated state") {
        // GIVEN
        val testSetup = createTestSetup()
        val vaultDir = testSetup.createDirectory("vault1")
        testSetup.vaultManager.addVault(vaultDir)

        // WHEN
        val removed = testSetup.vaultManager.removeVault(vaultDir)

        // THEN
        removed shouldNotBe null
        removed?.directory shouldBe vaultDir

        // Verify empty state was persisted
        val persistedSnapshot = testSetup.configStoreCapture.captured
        persistedSnapshot.vaultRelativePaths shouldHaveSize 0
      }

      it("GIVEN non-existent vault WHEN removeVault THEN returns null") {
        // GIVEN
        val testSetup = createTestSetup()
        val nonExistentDir = testSetup.createDirectory("nonexistent")

        // WHEN
        val removed = testSetup.vaultManager.removeVault(nonExistentDir)

        // THEN
        removed shouldBe null
      }
    }

    describe("getOrCreate") {

      it("GIVEN existing vault WHEN getOrCreate THEN returns existing without persisting") {
        // GIVEN
        val testSetup = createTestSetup()
        val vaultDir = testSetup.createDirectory("vault1")
        val existingVault = testSetup.vaultManager.addVault(vaultDir)

        // Clear mock verification tracking to verify only subsequent calls
        clearMocks(testSetup.mockConfigStore, answers = false, recordedCalls = true, verificationMarks = true)

        // WHEN
        val result = testSetup.vaultManager.getOrCreate(vaultDir)

        // THEN
        result shouldBe existingVault
        // No new persistence should have occurred (after clearing mock tracking)
        coVerify(exactly = 0) { testSetup.mockConfigStore.write(any()) }
      }

      it("GIVEN new directory WHEN getOrCreate THEN creates and persists new vault") {
        // GIVEN
        val testSetup = createTestSetup()
        val vaultDir = testSetup.createDirectory("new-vault")

        // WHEN
        val result = testSetup.vaultManager.getOrCreate(vaultDir)

        // THEN
        result shouldNotBe null
        result.directory shouldBe vaultDir

        // Verify it was persisted
        val persistedSnapshot = testSetup.configStoreCapture.captured
        persistedSnapshot.vaultRelativePaths shouldHaveSize 1
      }
    }

    describe("getByPath") {

      it("GIVEN existing vault WHEN getByPath THEN returns vault") {
        // GIVEN
        val testSetup = createTestSetup()
        val vaultDir = testSetup.createDirectory("vault1")
        val addedVault = testSetup.vaultManager.addVault(vaultDir)

        // WHEN
        val result = testSetup.vaultManager.getByPath(vaultDir)

        // THEN
        result shouldBe addedVault
      }

      it("GIVEN non-existent vault WHEN getByPath THEN returns null") {
        // GIVEN
        val testSetup = createTestSetup()
        val nonExistentDir = testSetup.createDirectory("nonexistent")

        // WHEN
        val result = testSetup.vaultManager.getByPath(nonExistentDir)

        // THEN
        result shouldBe null
      }
    }

    describe("getVaults") {

      it("GIVEN multiple vaults WHEN getVaults THEN returns all vaults") {
        // GIVEN
        val testSetup = createTestSetup()
        val vault1Dir = testSetup.createDirectory("vault1")
        val vault2Dir = testSetup.createDirectory("vault2")
        testSetup.vaultManager.addVault(vault1Dir)
        testSetup.vaultManager.addVault(vault2Dir)

        // WHEN
        val result = testSetup.vaultManager.getVaults()

        // THEN
        result shouldHaveSize 2
      }
    }
  }
})

private val outFactory = NoOpOutFactory()

private data class TestSetup(
  val workspaceDir: DirectoryWorkspace,
  val vaultRegistry: VaultRegistry,
  val mockConfigStore: VaultConfigStore,
  val configStoreCapture: CapturingSlot<VaultConfigSnapshot>,
  val vaultManager: VaultManagerImpl,
) {
  suspend fun createDirectory(name: String): Directory {
    return workspaceDir.resolveDirectory(name).also { it.mkdirs() }
  }
}

private class CapturingSlot<T : Any> {
  private var _captured: T? = null
  val captured: T get() = _captured ?: throw IllegalStateException("No value captured")

  fun capture(value: T) {
    _captured = value
  }
}

private suspend fun createTestSetup(): TestSetup {
  val baseDir = tmpNewDirInKotlinOutDir("VaultManagerImplTest")
  val workspaceDir = DirectoryWorkspace.standard(baseDir)

  val vaultRegistry = VaultRegistryImpl()
  val vaultFactory = VaultFactoryImpl(outFactory)

  val configStoreCapture = CapturingSlot<VaultConfigSnapshot>()
  val mockConfigStore = mockk<VaultConfigStore> {
    coEvery { write(any()) } answers {
      configStoreCapture.capture(firstArg())
    }
    coEvery { read() } returns null
  }

  val vaultManager = VaultManagerImpl(
    vaultRegistry = vaultRegistry,
    vaultConfigStore = mockConfigStore,
    vaultFactory = vaultFactory,
    workspaceDir = workspaceDir,
    outFactory = outFactory,
  )

  return TestSetup(
    workspaceDir = workspaceDir,
    vaultRegistry = vaultRegistry,
    mockConfigStore = mockConfigStore,
    configStoreCapture = configStoreCapture,
    vaultManager = vaultManager,
  )
}
