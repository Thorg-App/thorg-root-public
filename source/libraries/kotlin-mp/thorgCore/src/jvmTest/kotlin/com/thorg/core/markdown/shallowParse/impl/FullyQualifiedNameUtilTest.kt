package com.thorg.core.markdown.shallowParse.impl

import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

class FullyQualifiedNameUtilTest :
  AsgardDescribeSpec({

    describe("GIVEN lowercase vault and note names") {
      val vaultName = "myvault"
      val noteName = "some.note.name"

      describe("WHEN combine") {
        val result = FullyQualifiedNameUtil.combine(vaultName, noteName)

        it("THEN returns vault/notename") {
          result shouldBe "myvault/some.note.name"
        }
      }
    }

    describe("GIVEN uppercase vault name in non-release build") {
      val vaultName = "MyVault"
      val noteName = "some.note.name"

      describe("WHEN combine") {
        it("THEN verification fails with AsgardVerifyException") {
          shouldThrow<AsgardVerifyException> {
            FullyQualifiedNameUtil.combine(vaultName, noteName)
          }
        }
      }
    }

    describe("GIVEN uppercase note name in non-release build") {
      val vaultName = "myvault"
      val noteName = "Some.Note.Name"

      describe("WHEN combine") {
        it("THEN verification fails with AsgardVerifyException") {
          shouldThrow<AsgardVerifyException> {
            FullyQualifiedNameUtil.combine(vaultName, noteName)
          }
        }
      }
    }
  })
