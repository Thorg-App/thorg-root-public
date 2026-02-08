package com.thorg.core.data.core.vault.impl

import com.asgard.core.file.Directory
import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.core.testTools.tmpNewDirInKotlinOutDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.exception.VaultAlreadyExistsException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

/**
 * Tests for [VaultRegistryImpl].
 *
 * Verifies thread-safe in-memory vault tracking operations.
 */
class VaultRegistryImplTest : AsgardDescribeSpec({

  describe("VaultRegistry") {

    describe("add") {

      it("GIVEN empty registry WHEN add vault THEN vault is added") {
        // GIVEN
        val registry = VaultRegistryImpl()
        val vault = createTestVault("vault1")

        // WHEN
        registry.add(vault)

        // THEN
        registry.getAll() shouldHaveSize 1
        registry.getByPath(vault.directory) shouldBe vault
      }

      it("GIVEN vault already exists WHEN add same path THEN throws VaultAlreadyExistsException") {
        // GIVEN
        val registry = VaultRegistryImpl()
        val vault = createTestVault("vault1")
        registry.add(vault)

        // Create another vault at same directory path
        val duplicateVault = VaultImpl(vault.directory, outFactory)

        // WHEN/THEN
        shouldThrow<VaultAlreadyExistsException> {
          registry.add(duplicateVault)
        }
      }

      it("GIVEN existing vault WHEN add different vault THEN both vaults exist") {
        // GIVEN
        val registry = VaultRegistryImpl()
        val vault1 = createTestVault("vault1")
        val vault2 = createTestVault("vault2")
        registry.add(vault1)

        // WHEN
        registry.add(vault2)

        // THEN
        registry.getAll() shouldHaveSize 2
      }
    }

    describe("remove") {

      it("GIVEN vault exists WHEN remove THEN returns removed vault") {
        // GIVEN
        val registry = VaultRegistryImpl()
        val vault = createTestVault("vault1")
        registry.add(vault)

        // WHEN
        val removed = registry.remove(vault.directory)

        // THEN
        removed shouldBe vault
        registry.getAll().shouldBeEmpty()
      }

      it("GIVEN vault does not exist WHEN remove THEN returns null") {
        // GIVEN
        val registry = VaultRegistryImpl()
        val directory = createTestDirectory("nonexistent")

        // WHEN
        val removed = registry.remove(directory)

        // THEN
        removed shouldBe null
      }
    }

    describe("getByPath") {

      it("GIVEN vault exists WHEN getByPath THEN returns vault") {
        // GIVEN
        val registry = VaultRegistryImpl()
        val vault = createTestVault("vault1")
        registry.add(vault)

        // WHEN
        val result = registry.getByPath(vault.directory)

        // THEN
        result shouldBe vault
      }

      it("GIVEN vault does not exist WHEN getByPath THEN returns null") {
        // GIVEN
        val registry = VaultRegistryImpl()
        val directory = createTestDirectory("nonexistent")

        // WHEN
        val result = registry.getByPath(directory)

        // THEN
        result shouldBe null
      }
    }

    describe("getAll") {

      it("GIVEN empty registry WHEN getAll THEN returns empty list") {
        // GIVEN
        val registry = VaultRegistryImpl()

        // WHEN
        val result = registry.getAll()

        // THEN
        result.shouldBeEmpty()
      }

      it("GIVEN multiple vaults WHEN getAll THEN returns all vaults") {
        // GIVEN
        val registry = VaultRegistryImpl()
        val vault1 = createTestVault("vault1")
        val vault2 = createTestVault("vault2")
        val vault3 = createTestVault("vault3")
        registry.add(vault1)
        registry.add(vault2)
        registry.add(vault3)

        // WHEN
        val result = registry.getAll()

        // THEN
        result shouldHaveSize 3
      }
    }
  }
})

private val outFactory = NoOpOutFactory()

private suspend fun createTestDirectory(name: String): Directory {
  val baseDir = tmpNewDirInKotlinOutDir("VaultRegistryImplTest")
  return baseDir.resolveDirectory(name).also { it.mkdirs() }
}

private suspend fun createTestVault(name: String): VaultImpl {
  val directory = createTestDirectory(name)
  return VaultImpl(directory, outFactory)
}
