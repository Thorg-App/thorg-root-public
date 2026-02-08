package com.thorg.core.data.core.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.test.mock.Mocker
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.testsetup.VaultMocker
import io.kotest.matchers.string.shouldContain

class StubNoteImplTest :
  AsgardDescribeSpec({

    describe("serialization tests") {
      it("should work with val") {
        val stub =
          StubNoteImpl.create(
            noteNameLowercase = "somenote.one",
            vault = VaultMocker.mockVault("vault-1"),
            noteSupportProviders = Mocker.mockRelaxed(),
          )

        val json = Val(stub, ValType.NOTE).toJson()

        json shouldContain "somenote.one"
        json shouldContain "vault-1"
      }
    }
  })
