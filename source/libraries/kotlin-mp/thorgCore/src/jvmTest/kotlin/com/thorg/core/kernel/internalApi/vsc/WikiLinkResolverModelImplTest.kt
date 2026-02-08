package com.thorg.core.kernel.internalApi.vsc

import com.asgard.test.mock.Mocker
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Note
import com.thorg.core.kernel.impl.internalApi.vsc.WikiLinkResolverModelImpl
import com.thorg.testsetup.NoteMocker
import com.thorg.testsetup.VaultMocker
import com.thorg.testsetup.mocks.FakeNoteNameIndex
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

class WikiLinkResolverModelImplTest : AsgardDescribeSpec({

    describe("getMetadataForWikiLink") {

        describe("GIVEN a single note matching the target name") {
            val note = mockNoteFull("my-note", vaultName = "vault-1", path = "/vaults/vault-1/my-note.md")
            val model = modelWith("my-note" to listOf(note))

            describe("WHEN getMetadataForWikiLink is called") {
                val result = model.getMetadataForWikiLink(target = "my-note", selectedNoteId = null)

                it("THEN returns a single-element list") {
                    result shouldHaveSize 1
                }

                it("THEN title matches the note title") {
                    result.first().title shouldBe note.title
                }

                it("THEN id matches the note id") {
                    result.first().id shouldBe note.id
                }

                it("THEN vaultName matches the note vault name") {
                    result.first().vaultName shouldBe "vault-1"
                }

                it("THEN path matches the note full file path") {
                    result.first().path shouldBe "/vaults/vault-1/my-note.md"
                }
            }
        }

        describe("GIVEN multiple notes across vaults matching the target name") {
            val noteA = mockNoteFull("shared-note", vaultName = "vault-a", path = "/vaults/vault-a/shared-note.md")
            val noteB = mockNoteFull("shared-note", vaultName = "vault-b", path = "/vaults/vault-b/shared-note.md")
            val model = modelWith("shared-note" to listOf(noteA, noteB))

            describe("WHEN getMetadataForWikiLink is called") {
                val result = model.getMetadataForWikiLink(target = "shared-note", selectedNoteId = null)

                it("THEN returns one entry per matching note") {
                    result shouldHaveSize 2
                }

                it("THEN first entry has vault-a") {
                    result[0].vaultName shouldBe "vault-a"
                }

                it("THEN second entry has vault-b") {
                    result[1].vaultName shouldBe "vault-b"
                }
            }
        }

        describe("GIVEN no notes match the target name") {
            val model = modelWith()

            describe("WHEN getMetadataForWikiLink is called") {
                val result = model.getMetadataForWikiLink(target = "non-existent", selectedNoteId = null)

                it("THEN returns an empty list") {
                    result.shouldBeEmpty()
                }
            }
        }

        describe("GIVEN multiple notes match AND selectedNoteId is provided") {
            val noteA = mockNoteFull("dup-note", vaultName = "vault-a", path = "/vaults/vault-a/dup-note.md", noteId = "id-a")
            val noteB = mockNoteFull("dup-note", vaultName = "vault-b", path = "/vaults/vault-b/dup-note.md", noteId = "id-b")
            val model = modelWith("dup-note" to listOf(noteA, noteB))

            describe("WHEN getMetadataForWikiLink is called with selectedNoteId matching noteB") {
                val result = model.getMetadataForWikiLink(
                    target = "dup-note",
                    selectedNoteId = noteB.id,
                )

                it("THEN returns only the note matching that ID") {
                    result shouldHaveSize 1
                }

                it("THEN the returned note has the matching vault") {
                    result.first().vaultName shouldBe "vault-b"
                }
            }
        }

        describe("GIVEN selectedNoteId is provided but no note has that ID") {
            val note = mockNoteFull("some-note", vaultName = "vault-1", path = "/vaults/vault-1/some-note.md")
            val model = modelWith("some-note" to listOf(note))

            describe("WHEN getMetadataForWikiLink is called with non-matching selectedNoteId") {
                val result = model.getMetadataForWikiLink(
                    target = "some-note",
                    selectedNoteId = "non-matching-id",
                )

                it("THEN returns an empty list") {
                    result.shouldBeEmpty()
                }
            }
        }

        describe("GIVEN target name has mixed case") {
            val note = mockNoteFull("case-note", vaultName = "vault-1", path = "/vaults/vault-1/case-note.md")
            val model = modelWith("case-note" to listOf(note))

            describe("WHEN getMetadataForWikiLink is called with MiXeD CaSe") {
                val result = model.getMetadataForWikiLink(target = "Case-Note", selectedNoteId = null)

                it("THEN lookup uses lowercase (finds the note)") {
                    result shouldHaveSize 1
                }
            }
        }
    }

    describe("getTransclusionContent") {

        describe("GIVEN a note matching the target") {
            val markdownContent = "# Hello\nSome transclusion content"
            val note = mockNoteFull(
                "transc-note",
                vaultName = "vault-1",
                path = "/vaults/vault-1/transc-note.md",
                markdownContent = markdownContent,
            )
            val model = modelWith("transc-note" to listOf(note))

            describe("WHEN getTransclusionContent is called") {
                val result = model.getTransclusionContent(target = "transc-note", selectedNoteId = null)

                it("THEN returns a single-element list") {
                    result shouldHaveSize 1
                }

                it("THEN title matches the note title") {
                    result.first().note.title shouldBe note.title
                }

                it("THEN id matches the note id") {
                    result.first().note.id shouldBe note.id
                }

                it("THEN vaultName matches the note vault name") {
                    result.first().note.vaultName shouldBe "vault-1"
                }

                it("THEN path matches the note full file path") {
                    result.first().note.path shouldBe "/vaults/vault-1/transc-note.md"
                }

                it("THEN returns rawMarkdownWithoutFrontmatter from markdownContentRaw") {
                    result.first().rawMarkdownWithoutFrontmatter shouldBe markdownContent
                }
            }
        }

        describe("GIVEN a stub note with empty markdown content") {
            val note = mockNoteFull(
                "stub-note",
                vaultName = "vault-1",
                path = "/vaults/vault-1/stub-note.md",
                markdownContent = "",
                isStub = true,
            )
            val model = modelWith("stub-note" to listOf(note))

            describe("WHEN getTransclusionContent is called") {
                val result = model.getTransclusionContent(target = "stub-note", selectedNoteId = null)

                it("THEN returns entry with empty rawMarkdownWithoutFrontmatter") {
                    result shouldHaveSize 1
                    result.first().rawMarkdownWithoutFrontmatter shouldBe ""
                }
            }
        }
    }
})

// -- Test helpers --

/**
 * Creates a mock [Note] with vault name, file path, and optional markdown content configured.
 *
 * Extends [NoteMocker.mockNoteWithName] with additional vault and path setup.
 *
 * @param noteId Optional explicit ID. When null, uses the default ID generated by [NoteMocker].
 *               Useful when multiple notes share the same name but need distinct IDs.
 */
private fun mockNoteFull(
    noteName: String,
    vaultName: String,
    path: String,
    markdownContent: String = "",
    isStub: Boolean = false,
    noteId: String? = null,
): Note {
    val note = NoteMocker.mockNoteWithName(noteName, isStub = isStub)
    val vault = VaultMocker.mockVault(name = vaultName)
    Mocker.every { note.vault } returns vault
    Mocker.every { note.fullFilePathStr } returns path
    Mocker.every { note.markdownContentRaw() } returns markdownContent
    if (noteId != null) {
        Mocker.every { note.id } returns noteId
    }
    return note
}

/**
 * Creates a [WikiLinkResolverModelImpl] backed by a [FakeNoteNameIndex]
 * that returns configured notes for given name lookups.
 */
private fun modelWith(
    vararg entries: Pair<String, List<Note>>,
): WikiLinkResolverModelImpl {
    val index = FakeNoteNameIndex(entries.toMap())
    return WikiLinkResolverModelImpl(noteNameIndex = index)
}

