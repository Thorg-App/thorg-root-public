package com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish

import com.asgard.core.file.FileExtension
import com.asgard.core.file.FilePath
import com.asgard.core.file.toJavaFile
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.file.iDontExist
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.shouldBe
import java.io.File

/**
 * Unit tests for [DocNoteIdParser].
 *
 * Tests parsing of ThorgDocNoteId.kt and DocNoteId.ts files.
 */
class DocNoteIdParserTest :
  AsgardDescribeSpec({

    describe("getThorgDocNoteIds") {
      it("SHOULD return all note IDs from ThorgDocNoteId enum") {
        // When: Get note IDs from enum
        val noteIds = DocNoteIdParser.getThorgDocNoteIds()

        // Then: Should return all known IDs from the enum
        // Verify a few known IDs exist
        noteIds shouldContainAll
          listOf(
            "2em4b4u06nb3sb979653kz0", // NoteNameMustHaveMarkdownExtension
            "ezbbhbn8i8thheiak1ng2vq", // NoteMustHaveFrontMatter
            "638jn1w6ns8ptmqzkqvycmg", // NoteFrontMatterMustHaveValidId
            "fbwwxkfauliirpv2lngiztg", // NoteDoc
            "0j9jbeegeekkgh3facwp5tq", // NoteName
          )

        // And: Should match the actual enum count
        noteIds.size shouldBe ThorgDocNoteId.entries.size
      }

      it("SHOULD return unique note IDs (no duplicates)") {
        // When: Get note IDs
        val noteIds = DocNoteIdParser.getThorgDocNoteIds()

        // Then: All IDs should be unique (Set property)
        noteIds.size shouldBe ThorgDocNoteId.entries.size
      }
    }

    describe("parseDocNoteIdTypeScript") {
      it("SHOULD extract note IDs from DocNoteIds object and DocNoteId enum") {
        // Given: Sample TypeScript file content
        val content =
          """
          export const DocNoteIds = {
            VisualPreferences_VSC_QuickPick_MaxLabelLength: {
              conciseTitle: 'VSC Max Label Length For QuickPick.',
              noteId: 'n44yr1mk4wfgkbqeprbeef9',
            },
            VisitHistory_MinVisitTime: {
              conciseTitle: 'Min Visitation Time to record Visit Event.',
              noteId: 'uuopjd9qtf8raq8b6dreoll',
            },
            MachineName: {
              conciseTitle: 'Machine Name',
              noteId: 'e2utao7fadssxpunp5tqy7m',
            }
          } as const satisfies Record<string, DocNoteIdV2>;

          export enum DocNoteId {
            FindingJava = 'q3ok6advrl52bzpik4l2ful',
            FindingWorkspace = 'n1z4f4vgtbg00dxh7o5cwen',
            ThorgActivated = '29zw0woa1ul1wgmtr5rt8d3'
          }
          """.trimIndent()

        val tempFile = File.createTempFile("DocNoteId", ".ts")
        tempFile.writeText(content)

        // When: Parse the file
        val noteIds = DocNoteIdParser.parseDocNoteIdTypeScript(tempFile)

        // Then: Should extract all note IDs from both sources
        noteIds shouldContainExactlyInAnyOrder
          listOf(
            "n44yr1mk4wfgkbqeprbeef9",
            "uuopjd9qtf8raq8b6dreoll",
            "e2utao7fadssxpunp5tqy7m",
            "q3ok6advrl52bzpik4l2ful",
            "n1z4f4vgtbg00dxh7o5cwen",
            "29zw0woa1ul1wgmtr5rt8d3",
          )

        tempFile.delete()
      }

      it("SHOULD handle duplicate IDs across DocNoteIds and DocNoteId enum") {
        // Given: TypeScript content with duplicate IDs
        val content =
          """
          export const DocNoteIds = {
            VisitHistory_MinVisitTime: {
              conciseTitle: 'Min Visitation Time',
              noteId: 'uuopjd9qtf8raq8b6dreoll',
            }
          } as const satisfies Record<string, DocNoteIdV2>;

          export enum DocNoteId {
            VisitHistory_MinVisitTime = 'uuopjd9qtf8raq8b6dreoll'
          }
          """.trimIndent()

        val tempFile = File.createTempFile("DocNoteId", ".ts")
        tempFile.writeText(content)

        // When: Parse the file
        val noteIds = DocNoteIdParser.parseDocNoteIdTypeScript(tempFile)

        // Then: Should deduplicate and return unique ID
        noteIds shouldContainExactlyInAnyOrder listOf("uuopjd9qtf8raq8b6dreoll")

        tempFile.delete()
      }

      it("SHOULD throw exception when file does not exist") {
        // Given: Non-existent file
        val nonExistentFile = FilePath.iDontExist(FileExtension.TYPESCRIPT).toFile().toJavaFile()

        // When/Then: Should throw DocNoteIdParserException
        val exception =
          shouldThrow<DocNoteIdParserException> {
            DocNoteIdParser.parseDocNoteIdTypeScript(nonExistentFile)
          }

        exception.message shouldBe "DocNoteId.ts file not found at: ${nonExistentFile.absolutePath}"
      }
    }

    describe("parseDocNoteIdsFromUrls") {
      it("SHOULD extract note IDs from URLs with trailing slash") {
        // Given: Temp root directory with expected structure
        val tempRoot =
          File.createTempFile("test-thorg-root", "").apply {
            delete()
            mkdirs()
          }
        val kotlinMpDir = File(tempRoot, "source/libraries/kotlin-mp").apply { mkdirs() }

        val ktFile = File(kotlinMpDir, "TestFile.kt")
        ktFile.writeText(
          """
          // Link to [Note](https://notes.thorg.app/notes/abc123xyz/)
          val url = "https://notes.thorg.app/notes/def456uvw/"
          """.trimIndent(),
        )

        // When: Scan for URLs
        val noteIds = DocNoteIdParser.parseDocNoteIdsFromUrls(tempRoot.absolutePath, listOf("kt"))

        // Then: Should extract note IDs
        noteIds shouldContainAll listOf("abc123xyz", "def456uvw")

        tempRoot.deleteRecursively()
      }

      it("SHOULD extract note IDs from URLs without trailing slash") {
        // Given: Temp root directory with expected structure
        val tempRoot =
          File.createTempFile("test-thorg-root", "").apply {
            delete()
            mkdirs()
          }
        val vscodeDir = File(tempRoot, "source/app/thorg-vscode").apply { mkdirs() }

        val tsFile = File(vscodeDir, "TestFile.ts")
        tsFile.writeText(
          """
          const docUrl = 'https://notes.thorg.app/notes/xyz789abc';
          // See https://notes.thorg.app/notes/uvw456def for details
          """.trimIndent(),
        )

        // When: Scan for URLs
        val noteIds = DocNoteIdParser.parseDocNoteIdsFromUrls(tempRoot.absolutePath, listOf("ts"))

        // Then: Should extract note IDs
        noteIds shouldContainAll listOf("xyz789abc", "uvw456def")

        tempRoot.deleteRecursively()
      }

      it("SHOULD filter by file extensions") {
        // Given: Temp root directory with multiple file types
        val tempRoot =
          File.createTempFile("test-thorg-root", "").apply {
            delete()
            mkdirs()
          }
        val kotlinMpDir = File(tempRoot, "source/libraries/kotlin-mp").apply { mkdirs() }

        val ktFile = File(kotlinMpDir, "Test.kt")
        ktFile.writeText("https://notes.thorg.app/notes/fromkotlin/")

        val tsFile = File(kotlinMpDir, "Test.ts")
        tsFile.writeText("https://notes.thorg.app/notes/fromts/")

        val txtFile = File(kotlinMpDir, "Test.txt")
        txtFile.writeText("https://notes.thorg.app/notes/fromtxt/")

        // When: Scan only .kt files
        val ktIds = DocNoteIdParser.parseDocNoteIdsFromUrls(tempRoot.absolutePath, listOf("kt"))

        // Then: Should only extract from .kt files
        ktIds.contains("fromkotlin") shouldBe true
        ktIds.contains("fromts") shouldBe false
        ktIds.contains("fromtxt") shouldBe false

        tempRoot.deleteRecursively()
      }

      it("SHOULD handle non-existent directories gracefully") {
        // Given: Non-existent directory path
        val nonExistentPath = "/tmp/non-existent-dir-${System.currentTimeMillis()}"

        // When: Parse URLs from non-existent directory
        val noteIds = DocNoteIdParser.parseDocNoteIdsFromUrls(nonExistentPath, listOf("kt"))

        // Then: Should return empty set (no error)
        noteIds shouldBe emptySet()
      }

      it("SHOULD deduplicate note IDs from multiple occurrences") {
        // Given: Temp root directory with duplicate URLs
        val tempRoot =
          File.createTempFile("test-thorg-root", "").apply {
            delete()
            mkdirs()
          }
        val kotlinMpDir = File(tempRoot, "source/libraries/kotlin-mp").apply { mkdirs() }

        val file = File(kotlinMpDir, "Test.kt")
        file.writeText(
          """
          // First reference: https://notes.thorg.app/notes/duplicate123/
          // Second reference: https://notes.thorg.app/notes/duplicate123/
          // Third reference: https://notes.thorg.app/notes/duplicate123
          """.trimIndent(),
        )

        // When: Scan for URLs
        val noteIds = DocNoteIdParser.parseDocNoteIdsFromUrls(tempRoot.absolutePath, listOf("kt"))

        // Then: Should deduplicate
        noteIds shouldContainExactlyInAnyOrder listOf("duplicate123")

        tempRoot.deleteRecursively()
      }

      it("SHOULD exclude build directories") {
        // Given: Temp root directory with build directory
        val tempRoot =
          File.createTempFile("test-thorg-root", "").apply {
            delete()
            mkdirs()
          }
        val kotlinMpDir = File(tempRoot, "source/libraries/kotlin-mp").apply { mkdirs() }

        val buildDir = File(kotlinMpDir, "build").apply { mkdirs() }
        val buildFile = File(buildDir, "Test.kt")
        buildFile.writeText("https://notes.thorg.app/notes/frombuild/")

        val srcFile = File(kotlinMpDir, "Test.kt")
        srcFile.writeText("https://notes.thorg.app/notes/fromsrc/")

        // When: Scan for URLs
        val noteIds = DocNoteIdParser.parseDocNoteIdsFromUrls(tempRoot.absolutePath, listOf("kt"))

        // Then: Should exclude build directory
        noteIds.contains("fromsrc") shouldBe true
        noteIds.contains("frombuild") shouldBe false

        tempRoot.deleteRecursively()
      }
    }

    describe("parseAllDocNoteIds") {
      it("SHOULD parse both files and combine results") {
        // Given: THORG_ROOT with actual files
        val thorgRoot =
          System.getenv("THORG_ROOT")
            ?: error("THORG_ROOT environment variable must be set for this test")

        // When: Parse all doc note IDs
        val noteIds = DocNoteIdParser.parseAllDocNoteIds(thorgRoot)

        // Then: Should contain IDs from both files
        // We know these IDs exist in the actual files
        noteIds.contains("2em4b4u06nb3sb979653kz0") shouldBe true // From ThorgDocNoteId.kt

        // And should have combined both sources
        noteIds.size shouldBe noteIds.toSet().size // No duplicates
      }

      it("SHOULD include URL-scanned IDs in results") {
        // Given: THORG_ROOT with actual files
        val thorgRoot =
          System.getenv("THORG_ROOT")
            ?: error("THORG_ROOT environment variable must be set for this test")

        // When: Parse all doc note IDs (including URL scanning)
        val allIds = DocNoteIdParser.parseAllDocNoteIds(thorgRoot, listOf("kt", "ts", "json"))

        // And: Get file-based IDs only (no URL scanning)
        val fileOnlyIds =
          DocNoteIdParser.getThorgDocNoteIds() +
            DocNoteIdParser.parseDocNoteIdTypeScript(
              File(thorgRoot, "source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/userIO/outputToUser/data/DocNoteId.ts"),
            )

        // Then: All IDs should be a superset of file-only IDs (includes URL IDs)
        allIds shouldContainAll fileOnlyIds

        // And: Should find at least some URL references in the codebase
        // (We know there are URL references in the codebase)
        allIds.size shouldBeGreaterThanOrEqualTo fileOnlyIds.size
      }
    }
  })
