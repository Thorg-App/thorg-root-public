package com.thorg.core.data.impl

import com.asgard.core.platform.SimplifiedOS
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.testsetup.VaultMocker
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class BasicNoteMetadataFormatterImplWindowsIntegTest :
  AsgardDescribeSpec({

    describe("BasicNoteMetadataFormatterImpl on Windows").config(
      isIntegTestEnabled(simplifiedOSSpecific = SimplifiedOS.Windows),
    ) {
      val formatter = BasicNoteMetadataFormatterImpl()

      describe("GIVEN a vault at C:\\Users\\user\\my-vault") {
        val vault = VaultMocker.mockVaultForPath("C:\\Users\\user\\my-vault")

        describe("WHEN formatting note metadata for 'my-note'") {
          val result = formatter.formatFileInfoFromNoteName("my-note", vault)

          it("THEN fullFilePath uses backslash separator") {
            result.fullFilePath shouldBe "C:\\Users\\user\\my-vault\\my-note.md"
          }
        }
      }
    }
  })
