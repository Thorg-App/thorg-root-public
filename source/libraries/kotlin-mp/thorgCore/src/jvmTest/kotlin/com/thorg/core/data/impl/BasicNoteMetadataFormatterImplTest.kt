package com.thorg.core.data.impl

import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.BasicNoteMetadata
import com.thorg.core.data.core.vault.impl.VaultImpl
import io.kotest.matchers.shouldBe

class BasicNoteMetadataFormatterImplTest :
  AsgardDescribeSpec({
    describe("formatFileInfoFromNoteName") {

      it("constructs expected metadata given a valid note and vault") {

        val testNoteName = "my-test.Note-Name.String"
        val testVaultPath = filePath("my", "test", "vault", "path")
        val testVault = VaultImpl(
          directory = directory(testVaultPath.absoluteNormalizedPathStr),
          outFactory = outFactory,
        )

        val expectedBasicNoteMetadata =
          BasicNoteMetadata(
            fileNameWithoutExtension = "my-test.Note-Name.String",
            fileNameWithExtension = "my-test.Note-Name.String.md",
            fileNameWithoutExtensionLowercase = "my-test.note-name.string",
            fullFilePath = testVaultPath.resolveStrictlyPrefixed("$testNoteName.md").absoluteNormalizedPathStr,
            title = "String",
            parentNoteNameLowercase = "my-test.note-name",
          )

        val returnedMetadata = BasicNoteMetadataFormatterImpl().formatFileInfoFromNoteName(testNoteName, testVault)

        returnedMetadata shouldBe expectedBasicNoteMetadata
      }
    }
  })
