package com.thorg.core.data.impl

import com.asgard.AsgardEnvironment
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.impl.filePath
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.FakeNote
import com.thorg.testsetup.VaultMocker
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

class NoteUtilTest :
  AsgardDescribeSpec({

    describe("extractNoteNameFromFilePath") {

      it("SHOULD extract note name from file path") {
        val noteName =
          NoteUtil.extractNoteNameFromFilePath(
            filePath(
              getTmpDirRootCanonical(),
              "some-notes-dir",
              "note_NAME_1.md",
            ),
          )

        noteName shouldBe "note_NAME_1"
      }

      it("SHOULD preserve original case") {
        val noteName =
          NoteUtil.extractNoteNameFromFilePath(
            filePath(
              getTmpDirRootCanonical(),
              "MyNOTE.md",
            ),
          )

        noteName shouldBe "MyNOTE"
      }

      it("SHOULD handle note names with dots") {
        val noteName =
          NoteUtil.extractNoteNameFromFilePath(
            filePath(
              getTmpDirRootCanonical(),
              "parent.child.leaf.md",
            ),
          )

        noteName shouldBe "parent.child.leaf"
      }

      it("SHOULD throw when file does not have .md extension") {
        shouldThrow<AsgardBaseException> {
          NoteUtil.extractNoteNameFromFilePath(
            filePath(
              getTmpDirRootCanonical(),
              "some-file.txt",
            ),
          )
        }
      }
    }

    describe("extractLowercaseNoteName") {

      it("SHOULD extract lowercase note name from file path") {
        val noteNameLowercase =
          NoteUtil.extractLowercaseNoteName(
            filePath(
              getTmpDirRootCanonical(),
              "vault",
              "MyNote.md",
            ),
          )

        noteNameLowercase shouldBe "mynote"
      }

      it("SHOULD handle note names with dots") {
        val noteNameLowercase =
          NoteUtil.extractLowercaseNoteName(
            filePath(
              getTmpDirRootCanonical(),
              "Parent.Child.Leaf.md",
            ),
          )

        noteNameLowercase shouldBe "parent.child.leaf"
      }
    }

    describe("extractLowercaseFileNameWithoutExtensionFromPath") {

      it("SHOULD extract lowercase file name without extension") {
        val tmpRoot = getTmpDirRootCanonical()
        val testPath = filePath(tmpRoot, "vault", "SomeNote.md")

        val result =
          NoteUtil.extractLowercaseFileNameWithoutExtensionFromPath(
            testPath.absoluteNormalizedPathStr,
          )

        result shouldBe "somenote"
      }

      it("SHOULD handle file names with multiple dots") {
        val tmpRoot = getTmpDirRootCanonical()
        val testPath = filePath(tmpRoot, "vault", "parent.child.note.md")

        val result =
          NoteUtil.extractLowercaseFileNameWithoutExtensionFromPath(
            testPath.absoluteNormalizedPathStr,
          )

        result shouldBe "parent.child.note"
      }

      it("SHOULD throw when path does not end with .md") {
        val tmpRoot = getTmpDirRootCanonical()
        val testPath = filePath(tmpRoot, "vault", "notMarkdown.txt")

        shouldThrow<AsgardBaseException> {
          NoteUtil.extractLowercaseFileNameWithoutExtensionFromPath(
            testPath.absoluteNormalizedPathStr,
          )
        }
      }
    }

    describe("doesNoteMatchFilePath") {

      it("SHOULD return true WHEN note name and vault directory match") {
        // GIVEN
        val tmpRoot = getTmpDirRootCanonical()
        val vaultPath = filePath(tmpRoot, "testVault")
        val mockVault = VaultMocker.mockVaultForPath(vaultPath.absoluteNormalizedPathStr)
        val note = FakeNote(noteNameOriginalCase = "TestNote", vault = mockVault)
        val noteFilePath = filePath(tmpRoot, "testVault", "testnote.md")

        // WHEN
        val result = NoteUtil.doesNoteMatchFilePath(note, noteFilePath)

        // THEN
        result shouldBe true
      }

      it("SHOULD return true WHEN note name matches case-insensitively") {
        // GIVEN
        val tmpRoot = getTmpDirRootCanonical()
        val vaultPath = filePath(tmpRoot, "myVault")
        val mockVault = VaultMocker.mockVaultForPath(vaultPath.absoluteNormalizedPathStr)
        val note = FakeNote(noteNameOriginalCase = "MyNote", vault = mockVault)
        val noteFilePath = filePath(tmpRoot, "myVault", "MYNOTE.md")

        // WHEN
        val result = NoteUtil.doesNoteMatchFilePath(note, noteFilePath)

        // THEN
        result shouldBe true
      }

      it("SHOULD return false WHEN note name does not match") {
        // GIVEN
        val tmpRoot = getTmpDirRootCanonical()
        val vaultPath = filePath(tmpRoot, "vault")
        val mockVault = VaultMocker.mockVaultForPath(vaultPath.absoluteNormalizedPathStr)
        val note = FakeNote(noteNameOriginalCase = "NoteA", vault = mockVault)
        val noteFilePath = filePath(tmpRoot, "vault", "NoteB.md")

        // WHEN
        val result = NoteUtil.doesNoteMatchFilePath(note, noteFilePath)

        // THEN
        result shouldBe false
      }

      it("SHOULD return false WHEN vault directory does not match") {
        // GIVEN
        val tmpRoot = getTmpDirRootCanonical()
        val vaultPath = filePath(tmpRoot, "vault1")
        val mockVault = VaultMocker.mockVaultForPath(vaultPath.absoluteNormalizedPathStr)
        val note = FakeNote(noteNameOriginalCase = "MyNote", vault = mockVault)
        val noteFilePath = filePath(tmpRoot, "vault2", "mynote.md")

        // WHEN
        val result = NoteUtil.doesNoteMatchFilePath(note, noteFilePath)

        // THEN
        result shouldBe false
      }

      it("SHOULD return false WHEN both note name and vault do not match") {
        // GIVEN
        val tmpRoot = getTmpDirRootCanonical()
        val vaultPath = filePath(tmpRoot, "vault1")
        val mockVault = VaultMocker.mockVaultForPath(vaultPath.absoluteNormalizedPathStr)
        val note = FakeNote(noteNameOriginalCase = "NoteA", vault = mockVault)
        val noteFilePath = filePath(tmpRoot, "vault2", "NoteB.md")

        // WHEN
        val result = NoteUtil.doesNoteMatchFilePath(note, noteFilePath)

        // THEN
        result shouldBe false
      }
    }
  })
