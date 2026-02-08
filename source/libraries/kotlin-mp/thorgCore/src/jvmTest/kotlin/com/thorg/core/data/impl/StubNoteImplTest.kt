package com.thorg.core.data.impl

import com.asgard.core.util.hash.murmur3.toMurmur3Hash128Bit
import com.asgard.test.mock.Mocker.Companion.mock
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.impl.StubNoteImpl
import com.thorg.testsetup.extensions.mock
import io.kotest.matchers.shouldBe

class StubNoteImplTest :
  AsgardDescribeSpec({

    describe("GIVEN a stub note") {

      val mockVault = mock<Vault>()

      val note =
        StubNoteImpl.create(
          "tech.lang.java.some-name-with-dashes",
          mockVault,
          NoteSupportProviders.mock(true),
        )

      describe("MUST have valid:") {
        it("title") {
          note.title shouldBe "some-name-with-dashes"
        }

        it("noteNameOriginalCase") {
          note.noteNameOriginalCase shouldBe "tech.lang.java.some-name-with-dashes"
        }

        it("id should be murmur3 of noteNameLowercase") {
          note.id shouldBe "stub." + note.noteNameLowercase.toMurmur3Hash128Bit().toHexString()
        }

        it("vault") {
          note.vault shouldBe mockVault
        }
      }
    }
  })
