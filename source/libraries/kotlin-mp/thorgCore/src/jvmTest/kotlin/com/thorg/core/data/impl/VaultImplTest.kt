package com.thorg.core.data.impl

import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.vault.impl.VaultImpl
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

/**
 * Tests for [VaultImpl].
 *
 * Note: Registry-related tests (duplicate vault handling) are now in VaultRegistryImplTest.
 */
class VaultImplTest :
  AsgardDescribeSpec({

    describe("vault.toJson()") {

      val dirPath = filePath("tmp", "vault-serializataion-test")
      val dir = directory(dirPath.absoluteNormalizedPathStr)
      val vault = VaultImpl(dir, outFactory)
      val serialized = vault.toJson()

      it("should contain directory path") {
        // In JSON, backslashes are escaped (Windows paths), so escape them for comparison
        val jsonEscapedPath = dir.path.absoluteNormalizedPathStr.replace("\\", "\\\\")
        serialized shouldContain jsonEscapedPath
      }

      it("vault serialization is of expected format") {
        // Escape backslashes for JSON (Windows paths have backslashes that get escaped in JSON)
        val jsonEscapedPath = dirPath.absoluteNormalizedPathStr.replace("\\", "\\\\")
        serialized shouldBe "{\"directory\":\"${jsonEscapedPath}\"}"
      }
    }
  })
