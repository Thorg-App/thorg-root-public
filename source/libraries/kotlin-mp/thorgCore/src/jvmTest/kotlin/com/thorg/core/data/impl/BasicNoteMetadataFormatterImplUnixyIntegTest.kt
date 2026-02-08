package com.thorg.core.data.impl

import com.asgard.AsgardEnvironment
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.testsetup.VaultMocker
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class BasicNoteMetadataFormatterImplUnixyIntegTest :
  AsgardDescribeSpec({

    describe("BasicNoteMetadataFormatterImpl on Unixy").config(
      isIntegTestEnabled(SimplifiedOS.Unixy),
    ) {
      val tmpDir = getTmpDirRootCanonical()
      val formatter = BasicNoteMetadataFormatterImpl()

      describe("GIVEN a vault at \$tmpDir/my-vault") {
        val vault = VaultMocker.mockVaultForPath("$tmpDir/my-vault")

        describe("WHEN formatting note metadata for 'my-note'") {
          val result = formatter.formatFileInfoFromNoteName("my-note", vault)

          it("THEN fullFilePath uses forward slash separator") {
            result.fullFilePath shouldBe "$tmpDir/my-vault/my-note.md"
          }
        }
      }
    }
  })
