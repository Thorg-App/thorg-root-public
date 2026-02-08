package com.thorg.core.kernel.noteLifeCycle.createNewNote

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.util.time.currentMillis
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.kernel.data.internalApi.note.creation.GetSortedVaultsForNoteCreationRequest
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.visitHistory.awaitUnfocusWriteCompletionAndKernelToSettle
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.visitForTest
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay

@AnchorPoint("anchor_point.g0zIgzUujixZ8ImhkH9rJO6a.E")
@OptIn(ExperimentalKotest::class)
class CreateNewNote_getSortedVaultForCreation_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(CreateNewNote_getSortedVaultForCreation_IntegTest::class)

      describe("GIVEN 2 vaults").config(isIntegTestEnabled()) {
        kernel.vaults().size shouldBe 2

        val vault1 = kernel.vaults().first()
        val vault2 = kernel.vaults().last()

        describe("PARENT_TEST__CLEAN_SEPARATION: WHEN new note does have a parent in vault-1") {
          val note1 = kernel.createNewNote("parent_test_note1", vault = vault1)
          val note2 = kernel.createNewNote("parent_test_note2", vault = vault2)
          awaitKernelSettled()

          val request = GetSortedVaultsForNoteCreationRequest(note1.noteNameOriginalCase + ".child")

          describe("WHEN note from vault-1 had last visit") {
            kernel.visitHistoryService.visitForTest(note2)
            kernel.visitHistoryService.visitForTest(note1)
            kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

            val vaults =
              kernel.api.note.creation
                .getSortedVaultForCreation(request)

            it("Size of vaults should match") {
              vaults.size shouldBe 2
            }

            it("THEN vault-1 comes out on top") {
              vaults[0] shouldBe vault1
              vaults[1] shouldBe vault2
            }
          }

          describe("WHEN note from vault-2 had last visit") {
            kernel.visitHistoryService.visitForTest(note1)
            kernel.visitHistoryService.visitForTest(note2)
            kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

            val vaults =
              kernel.api.note.creation
                .getSortedVaultForCreation(request)

            it("Size of vaults should match") {
              vaults.size shouldBe 2
            }

            it("THEN vault-1 comes out on top") {
              vaults[0] shouldBe vault1
              vaults[1] shouldBe vault2
            }
          }
        }

        describe("PARENT_TEST__MULTI_PARENT: WHEN new note has multiple parents in different vaults") {
          val parentNoteName = "multi_parent_test_note"
          val note1 = kernel.createNewNote(parentNoteName, vault = vault1)
          val note2 = kernel.createNewNote(parentNoteName, vault = vault2)
          awaitKernelSettled()

          val request = GetSortedVaultsForNoteCreationRequest("$parentNoteName.child")

          describe("AND note from vault-1 had last visit") {
            kernel.visitHistoryService.visitForTest(note2)
            kernel.visitHistoryService.visitForTest(note1)
            kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

            val vaults =
              kernel.api.note.creation
                .getSortedVaultForCreation(request)

            it("Size of vaults should match") {
              vaults.size shouldBe 2
            }

            it("THEN vault-1 comes out on top") {
              vaults[0] shouldBe vault1
              vaults[1] shouldBe vault2
            }
          }

          describe("AND note from vault-2 had last visit") {
            kernel.visitHistoryService.visitForTest(note1)
            kernel.visitHistoryService.visitForTest(note2)
            kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

            val vaults =
              kernel.api.note.creation
                .getSortedVaultForCreation(request)

            it("Size of vaults should match") {
              vaults.size shouldBe 2
            }

            it("THEN vault-2 comes out on top") {
              vaults[0] shouldBe vault2
              vaults[1] shouldBe vault1
            }
          }
        }

        describe("NO_PARENT_TEST: WHEN new note does NOT have a parent") {
          val note1 = kernel.createNewNote("no_parent_test_note1", vault = vault1)
          val note2 = kernel.createNewNote("no_parent_test_note2", vault = vault2)
          awaitKernelSettled()

          val parentlessNoteName = "parentless-note"
          val request = GetSortedVaultsForNoteCreationRequest(parentlessNoteName)

          describe("AND note from vault-1 is had last visit") {
            kernel.visitHistoryService.visitForTest(note2)
            kernel.visitHistoryService.visitForTest(note1)
            kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

            var vaults =
              kernel.api.note.creation
                .getSortedVaultForCreation(request)

            it("Size of vaults should match") {
              vaults.size shouldBe 2
            }

            it("THEN vault-1 comes out on top") {
              vaults[0] shouldBe vault1
              vaults[1] shouldBe vault2
            }

            describe("BUT note from vault-2 had FOCUS event without recorded visit") {
              delay(1)
              kernel.visitHistoryService.enqueueUnresolvedEvent(
                UnresolvedPendingVisitEvent(
                  note2.filePath,
                  VisitAction.FOCUS,
                  currentMillis()
                )
              )

              vaults = kernel.api.note.creation.getSortedVaultForCreation(request)

              it("THEN vault-2 comes out on top") {
                vaults[0] shouldBe vault2
                vaults[1] shouldBe vault1
              }
            }
          }

          describe("AND note from vault-2 is had last visit") {
            kernel.visitHistoryService.visitForTest(note1)
            kernel.visitHistoryService.visitForTest(note2)
            kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

            val vaults =
              kernel.api.note.creation
                .getSortedVaultForCreation(request)

            it("Size of vaults should match") {
              vaults.size shouldBe 2
            }

            it("THEN vault-2 comes out on top") {
              vaults[0] shouldBe vault2
              vaults[1] shouldBe vault1
            }
          }
        }

        describe("ANCESTOR_TEST_CLEAN_SEPARATION: When a new note does not have a parent but has ancestors in a single vault") {
          kernel.createNewNote("ancestorL1", vault = vault1)
          val ourAncestor = kernel.createNewNote("ancestorL1.ancestorL2", vault = vault1)

          val anotherAncestor = kernel.createNewNote("ancestorAnother", vault = vault2)
          awaitKernelSettled()

          val request =
            GetSortedVaultsForNoteCreationRequest("${ourAncestor.noteNameOriginalCase}.stub1.stub2.descendantNote")

          describe("WHEN we create new descendent note") {
            describe("EVEN WHEN another ancestor had the last visit") {
              kernel.visitHistoryService.visitForTest(anotherAncestor)
              kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

              it("The vault of our ancestor should come out on top") {
                val vaults =
                  kernel.api.note.creation
                    .getSortedVaultForCreation(request)

                vaults.size shouldBe 2
                vaults[0] shouldBe vault1
                vaults[1] shouldBe vault2
              }
            }
          }
        }

        describe(
          "ANCESTOR_TEST_MULTI_ANCESTOR_AT_SAME_LEVEL: When a new note does not have a parent but has multiple ancestors in different vaults at the same level",
        ) {

          val ancestorNoteName = "commonAncestor_multi_ancestor_same_level"
          val ancestorVault1 = kernel.createNewNote(ancestorNoteName, vault = vault1)
          val ancestorVault2 = kernel.createNewNote(ancestorNoteName, vault = vault2)

          // The stubs that are going to use in this test don't yet exist. Hence, they won't
          // be returned by the note name index. To make this test more robust we will
          // create a sibling descendent note so that we have actual stubs in the index.
          kernel.createNewNote("$ancestorNoteName.stub1.stub2.siblingDescendentNote", vault = vault1)

          awaitKernelSettled()

          val request =
            GetSortedVaultsForNoteCreationRequest("$ancestorNoteName.stub1.stub2.descendantNote")

          describe("WHEN ancestor from vault1 had last visit") {
            kernel.visitHistoryService.visitForTest(ancestorVault2)
            kernel.visitHistoryService.visitForTest(ancestorVault1)
            kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

            it("THEN vault-1 comes out on top") {
              val vaults =
                kernel.api.note.creation
                  .getSortedVaultForCreation(request)

              vaults.size shouldBe 2
              vaults[0] shouldBe vault1
              vaults[1] shouldBe vault2
            }
          }

          describe("WHEN ancestor from vault2 had last visit") {
            kernel.visitHistoryService.visitForTest(ancestorVault1)
            kernel.visitHistoryService.visitForTest(ancestorVault2)
            kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

            it("THEN vault-2 comes out on top") {
              val vaults =
                kernel.api.note.creation
                  .getSortedVaultForCreation(request)

              vaults.size shouldBe 2
              vaults[0] shouldBe vault2
              vaults[1] shouldBe vault1
            }
          }
        }

        describe("ANCESTOR_TEST_MULTI_ANCESTOR_AT_DIFFERENT_LEVELS: ") {
          val ancestorCloserVault1 = kernel.createNewNote("ancestorL1_diff_levels.ancestorL2", vault = vault1)
          val ancestorFurtherUpVault2 = kernel.createNewNote("ancestorL1_diff_levels", vault = vault2)

          val request =
            GetSortedVaultsForNoteCreationRequest(ancestorCloserVault1.noteNameOriginalCase + ".stub1.stub2.descendantNote")

          describe("EVEN when ancestor further up had the last visit ") {
            kernel.visitHistoryService.visitForTest(ancestorFurtherUpVault2)
            kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

            it("The vault of the closer ancestor should come out on top") {
              val vaults =
                kernel.api.note.creation
                  .getSortedVaultForCreation(request)

              vaults.size shouldBe 2
              vaults[0] shouldBe vault1
              vaults[1] shouldBe vault2
            }
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext =
          ThorgTestContext(
            configOverrides =
              ConfigOverrides(
                visitationHistoryConfig =
                  VisitationHistoryConfigImpl(
                    minVisitationMillis = 0L,
                    autoUnfocusTtlMillis = 180_000L,
                  ),
              ),
          ),
      ),
  )
