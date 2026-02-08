package com.thorg.core.shallowParse

import com.asgard.core.exception.surface.AsgardIllegalStateException
import com.asgard.core.file.file
import com.asgard.core.file.impl.filePath
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.VaultGetter
import com.thorg.core.exception.VaultNotFoundException
import com.thorg.core.markdown.shallowParse.impl.VaultFinderImpl
import com.thorg.testsetup.VaultMocker
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

private fun vaultGetterOf(vaults: List<Vault>): VaultGetter = object : VaultGetter {
  override suspend fun getVaults(): List<Vault> = vaults
}

class VaultResolverImplTest :
  AsgardDescribeSpec({
    describe("VaultResolverImpl") {
      val vaultPath = filePath("vault").absoluteNormalizedPathStr
      val vault1Path = filePath("vault1").absoluteNormalizedPathStr
      val vault2Path = filePath("vault2").absoluteNormalizedPathStr

      val vault = VaultMocker.mockVaultForPath(vaultPath)
      val vault1 = VaultMocker.mockVaultForPath(vault1Path)
      val vault2 = VaultMocker.mockVaultForPath(vault2Path)
      val vaults = listOf(vault, vault1, vault2)
      val resolver = VaultFinderImpl(vaultGetterOf(vaults))

      context("when resolving a file inside a single vault") {
        it("should return the correct vault") {
          val file = file(filePath(vault1Path).resolveStrictlyPrefixed("file.md"))
          resolver.find(file) shouldBe vault1
        }
      }

      context("when resolving a file inside another vault") {
        it("should return the correct vault") {
          val file = file(filePath(vault2Path).resolveStrictlyPrefixed("file.md"))
          resolver.find(file) shouldBe vault2
        }
      }

      context("when resolving a file that is not in any vault") {
        it("should throw an VaultNotFoundException") {
          val file = file(filePath("outside").resolveStrictlyPrefixed("file.md"))
          shouldThrow<VaultNotFoundException> {
            resolver.find(file)
          }
        }
      }

      context("when resolving a file that is not in any vault by matches the vault prefix") {
        it("should throw an VaultNotFoundException") {
          val file = file(filePath("vault-prefix-file.md"))
          shouldThrow<VaultNotFoundException> {
            resolver.find(file)
          }
        }
      }

      context("when resolving a vault directory itself") {
        it("should return the vault") {
          resolver.find(file(vaultPath)) shouldBe vault
          resolver.find(file(vault1Path)) shouldBe vault1
          resolver.find(file(vault2Path)) shouldBe vault2
        }
      }
    }

    describe("when resolving a file that matches multiple vaults") {
      it("should throw an AsgardIllegalStateException") {
        val commonPath = filePath("common").absoluteNormalizedPathStr
        val commonSubdirPath = filePath("common", "subdir").absoluteNormalizedPathStr

        val overlappingVault1 = VaultMocker.mockVaultForPath(commonPath)
        val overlappingVault2 = VaultMocker.mockVaultForPath(commonSubdirPath)
        val resolverWithOverlap = VaultFinderImpl(vaultGetterOf(listOf(overlappingVault1, overlappingVault2)))
        val file = file(filePath(commonSubdirPath).resolveStrictlyPrefixed("file.md"))

        val exception =
          shouldThrow<AsgardIllegalStateException> {
            resolverWithOverlap.find(file)
          }
        exception.message shouldContain "multiple_vaults_found_for_single_file"
      }
    }
  })
