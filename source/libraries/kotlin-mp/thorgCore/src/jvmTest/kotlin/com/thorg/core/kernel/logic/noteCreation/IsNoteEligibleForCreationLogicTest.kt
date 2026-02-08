package com.thorg.core.kernel.logic.noteCreation

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.test.mock.Mocker
import com.thorg.core.data.core.Vault
import com.thorg.testsetup.NoteMocker
import com.thorg.testsetup.VaultMocker
import com.thorg.testsetup.mocks.FakeNoteNameIndex
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class IsNoteEligibleForCreationLogicTest :
  AsgardDescribeSpec({

    describe("checkEligibility") {

      describe("GIVEN valid name AND no existing note") {
        it("WHEN checkEligibility called THEN returns Eligible") {
          val emptyIndex = fakeIndexWithExistingNames()
          val logic = IsNoteEligibleForCreationLogic(emptyIndex)
          val request = IsNoteEligibleForCreationRequest("new-valid-note")

          val result = logic.checkEligibility(request)

          result shouldBe NoteCreationEligibilityResult.Eligible
        }
      }

      describe("GIVEN note name already exists in index") {
        it("WHEN checkEligibility called THEN returns NoteAlreadyExists") {
          val existingNoteName = "existing-note"
          val fakeIndex = fakeIndexWithExistingNames(existingNoteName)
          val logic = IsNoteEligibleForCreationLogic(fakeIndex)
          val request = IsNoteEligibleForCreationRequest(existingNoteName)

          val result = logic.checkEligibility(request)

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.NoteAlreadyExists>()
          result.noteName shouldBe existingNoteName
        }
      }

      describe("GIVEN existing note with different casing") {
        it("WHEN checkEligibility called with same name different case THEN returns NoteAlreadyExists") {
          val fakeIndex = fakeIndexWithExistingNames("existing-note")
          val logic = IsNoteEligibleForCreationLogic(fakeIndex)
          val request = IsNoteEligibleForCreationRequest("EXISTING-NOTE")

          val result = logic.checkEligibility(request)

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.NoteAlreadyExists>()
          result.noteName shouldBe "EXISTING-NOTE"
        }
      }

      describe("GIVEN note name does not exist") {
        val emptyFakeIndex = fakeIndexWithExistingNames()
        val logic = IsNoteEligibleForCreationLogic(emptyFakeIndex)

        describe("AND name contains forbidden character") {
          listOf(
            "note:with:colons" to ':',
            "note/with/slashes" to '/',
            "note<with>angle>brackets" to '<',
            "note|with|pipes" to '|',
            "note\\with\\backslashes" to '\\',
            "note\"with\"quotes" to '"',
            "note?with?questionmarks" to '?',
            "note*with*asterisks" to '*',
          ).forEach { (invalidName, forbiddenChar) ->
            it("WHEN checkEligibility called with [$forbiddenChar] THEN returns InvalidFileName") {
              val request = IsNoteEligibleForCreationRequest(invalidName)

              val result = logic.checkEligibility(request)

              result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
              result.noteName shouldBe invalidName
            }
          }
        }

        describe("AND name contains control character") {
          it("WHEN checkEligibility called with tab THEN returns InvalidFileName") {
            val request = IsNoteEligibleForCreationRequest("note\twith\ttab")

            val result = logic.checkEligibility(request)

            result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          }

          it("WHEN checkEligibility called with newline THEN returns InvalidFileName") {
            val request = IsNoteEligibleForCreationRequest("note\nwith\nnewline")

            val result = logic.checkEligibility(request)

            result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          }
        }

        describe("AND name ends with period") {
          it("WHEN checkEligibility called THEN returns InvalidFileName") {
            val request = IsNoteEligibleForCreationRequest("note-ending-with-period.")

            val result = logic.checkEligibility(request)

            result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          }
        }

        describe("AND name ends with space") {
          it("WHEN checkEligibility called THEN returns InvalidFileName") {
            val request = IsNoteEligibleForCreationRequest("note-ending-with-space ")

            val result = logic.checkEligibility(request)

            result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          }
        }

        describe("AND name is empty") {
          it("WHEN checkEligibility called THEN returns InvalidFileName") {
            val request = IsNoteEligibleForCreationRequest("")

            val result = logic.checkEligibility(request)

            result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          }
        }

        describe("AND name is whitespace only") {
          it("WHEN checkEligibility called THEN returns InvalidFileName") {
            val request = IsNoteEligibleForCreationRequest("   ")

            val result = logic.checkEligibility(request)

            result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          }
        }
      }
    }

    describe("isEligible") {
      describe("GIVEN valid name AND no existing note") {
        it("WHEN isEligible called THEN returns true") {
          val emptyIndex = fakeIndexWithExistingNames()
          val logic = IsNoteEligibleForCreationLogic(emptyIndex)
          val request = IsNoteEligibleForCreationRequest("valid-note")

          val result = logic.isEligible(request)

          result shouldBe true
        }
      }

      describe("GIVEN note already exists") {
        it("WHEN isEligible called THEN returns false") {
          val fakeIndex = fakeIndexWithExistingNames("existing-note")
          val logic = IsNoteEligibleForCreationLogic(fakeIndex)
          val request = IsNoteEligibleForCreationRequest("existing-note")

          val result = logic.isEligible(request)

          result shouldBe false
        }
      }

      describe("GIVEN invalid file name") {
        it("WHEN isEligible called THEN returns false") {
          val emptyIndex = fakeIndexWithExistingNames()
          val logic = IsNoteEligibleForCreationLogic(emptyIndex)
          val request = IsNoteEligibleForCreationRequest("invalid:name")

          val result = logic.isEligible(request)

          result shouldBe false
        }
      }
    }

    describe("checkFileNameValidity - detailed reason messages") {
      val emptyFakeIndex = fakeIndexWithExistingNames()
      val logic = IsNoteEligibleForCreationLogic(emptyFakeIndex)

      describe("GIVEN name contains forbidden characters") {
        it("WHEN checkFileNameValidity called THEN reason contains specific forbidden chars") {
          val result = logic.checkFileNameValidity("note:with<colons>")

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          result.reason shouldBe "Contains forbidden characters: [:], [<], [>]"
        }

        it("WHEN checkFileNameValidity called with single forbidden char THEN reason contains that char") {
          val result = logic.checkFileNameValidity("note|pipe")

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          result.reason shouldBe "Contains forbidden characters: [|]"
        }
      }

      describe("GIVEN name contains control characters") {
        it("WHEN checkFileNameValidity called THEN reason indicates control characters") {
          val result = logic.checkFileNameValidity("note\twith\ttab")

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          result.reason shouldBe "Contains control characters"
        }
      }

      describe("GIVEN name ends with period") {
        it("WHEN checkFileNameValidity called THEN reason indicates period ending") {
          val result = logic.checkFileNameValidity("note-ending-with-period.")

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          result.reason shouldBe "Name cannot end with a period"
        }
      }

      describe("GIVEN name ends with space") {
        it("WHEN checkFileNameValidity called THEN reason indicates space ending") {
          val result = logic.checkFileNameValidity("note-ending-with-space ")

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          result.reason shouldBe "Name cannot end with a space"
        }
      }

      describe("GIVEN name is blank") {
        it("WHEN checkFileNameValidity called with empty string THEN reason indicates blank") {
          val result = logic.checkFileNameValidity("")

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          result.reason shouldBe "Name cannot be blank"
        }

        it("WHEN checkFileNameValidity called with whitespace only THEN reason indicates blank") {
          val result = logic.checkFileNameValidity("   ")

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
          result.reason shouldBe "Name cannot be blank"
        }
      }

      describe("GIVEN valid name") {
        it("WHEN checkFileNameValidity called THEN returns null") {
          val result = logic.checkFileNameValidity("valid-note-name")

          result shouldBe null
        }
      }
    }

    describe("checkEligibilityForVault") {

      describe("GIVEN valid name AND no existing note in target vault") {
        it("WHEN checkEligibilityForVault called THEN returns Eligible") {
          val emptyIndex = fakeIndexWithVaultAwareNotes()
          val logic = IsNoteEligibleForCreationLogic(emptyIndex)
          val targetVault = VaultMocker.mockVaultForPath("/vaults/vault-a")

          val result = logic.checkEligibilityForVault("new-note", targetVault)

          result shouldBe NoteCreationEligibilityResult.Eligible
        }
      }

      describe("GIVEN note exists in target vault") {
        it("WHEN checkEligibilityForVault called THEN returns NoteAlreadyExistsInVault") {
          val vaultA = VaultMocker.mockVaultForPath("/vaults/vault-a")
          val notesWithVaults = mapOf("existing-note" to listOf(vaultA))
          val fakeIndex = fakeIndexWithVaultAwareNotes(notesWithVaults)
          val logic = IsNoteEligibleForCreationLogic(fakeIndex)

          val result = logic.checkEligibilityForVault("existing-note", vaultA)

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.NoteAlreadyExistsInVault>()
          result.noteName shouldBe "existing-note"
          result.vaultName shouldBe "vault-a"
        }
      }

      describe("GIVEN note exists in different vault") {
        it("WHEN checkEligibilityForVault called for different vault THEN returns Eligible") {
          val vaultA = VaultMocker.mockVaultForPath("/vaults/vault-a")
          val vaultB = VaultMocker.mockVaultForPath("/vaults/vault-b")
          val notesWithVaults = mapOf("existing-note" to listOf(vaultA))
          val fakeIndex = fakeIndexWithVaultAwareNotes(notesWithVaults)
          val logic = IsNoteEligibleForCreationLogic(fakeIndex)

          val result = logic.checkEligibilityForVault("existing-note", vaultB)

          result shouldBe NoteCreationEligibilityResult.Eligible
        }
      }

      describe("GIVEN invalid file name") {
        it("WHEN checkEligibilityForVault called THEN returns InvalidFileName") {
          val emptyIndex = fakeIndexWithVaultAwareNotes()
          val logic = IsNoteEligibleForCreationLogic(emptyIndex)
          val targetVault = VaultMocker.mockVaultForPath("/vaults/vault-a")

          val result = logic.checkEligibilityForVault("invalid:name", targetVault)

          result.shouldBeInstanceOf<NoteCreationEligibilityResult.InvalidFileName>()
        }
      }
    }
  })

/**
 * Creates a [FakeNoteNameIndex] that returns a mock note for names
 * in [existingNoteNames] (case-insensitive), empty list otherwise.
 */
private fun fakeIndexWithExistingNames(vararg existingNoteNames: String): FakeNoteNameIndex {
  val namesLowercase = existingNoteNames.map { it.lowercase() }.toSet()
  return FakeNoteNameIndex { noteNameLowercase ->
    if (noteNameLowercase in namesLowercase) {
      listOf(NoteMocker.mockNoteWithName(noteNameLowercase))
    } else {
      emptyList()
    }
  }
}

/**
 * Creates a [FakeNoteNameIndex] where each note name maps to mock notes
 * with specific vault assignments.
 */
private fun fakeIndexWithVaultAwareNotes(
  notesWithVaults: Map<String, List<Vault>> = emptyMap(),
): FakeNoteNameIndex =
  FakeNoteNameIndex { noteNameLowercase ->
    val vaultsForNote = notesWithVaults.entries
      .firstOrNull { it.key.lowercase() == noteNameLowercase }
      ?.value
    vaultsForNote?.map { vault ->
      val mockNote = NoteMocker.mockNoteWithName(noteNameLowercase)
      Mocker.every { mockNote.vault } returns vault
      mockNote
    } ?: emptyList()
  }
