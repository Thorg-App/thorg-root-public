package com.thorg.core.kernel.noteLifeCycle.update

import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

/**
 * Verifies that when a note with an existing `updated` field in frontmatter is edited,
 * the `updated` field value remains unchanged in the file.
 *
 * This test ensures backward compatibility for notes that already have the `updated` field,
 * even though new notes no longer include this field.
 */
@Suppress("ClassName")
@OptIn(ExperimentalKotest::class)
class UpdatedFieldPreservedOnEditIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("UpdatedFieldPreservedOnEditIntegTest").config(isIntegTestEnabled()) {

        describe("GIVEN a note with existing 'updated' field in frontmatter") {
          // Create frontmatter with an `updated` field
          val testUpdatedValue = "1234567890123"
          val frontMatterWithUpdated = FrontMatter(
            InternalYamlMap(
              mapOf(
                InternalYamlLiteral("updated") to InternalYamlLiteral(testUpdatedValue)
              )
            )
          )

          val originalContent = "Original content for update preservation test"
          val note = kernel.createNewNote(
            noteName = "testNote_preserveUpdatedField",
            noteContent = originalContent,
            frontMatter = frontMatterWithUpdated,
            vault = kernel.workspace().getVaults().first(),
            eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
          )
          awaitKernelSettled()

          it("THEN the note file contains the 'updated' field after creation") {
            val fileContent = note.file.readText()
            fileContent shouldContain "updated: $testUpdatedValue"
          }

          describe("WHEN the note content is modified and saved") {
            val newContent = "Modified content after update preservation test"
            kernel.workspace().noteMutator.updateNoteContentAndWriteToFile(
              note,
              newMarkdownContent = newContent,
              eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
            )
            awaitKernelSettled()

            it("THEN the 'updated' field value remains unchanged in the file") {
              val fileContentAfterEdit = note.file.readText()
              fileContentAfterEdit shouldContain "updated: $testUpdatedValue"
            }

            it("AND the new content is present in the file") {
              val fileContentAfterEdit = note.file.readText()
              fileContentAfterEdit shouldContain newContent
            }

            it("AND the original content is no longer present") {
              val fileContentAfterEdit = note.file.readText()
              fileContentAfterEdit.contains(originalContent) shouldBe false
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
